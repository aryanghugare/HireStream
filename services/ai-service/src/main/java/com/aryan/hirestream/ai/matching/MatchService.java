package com.aryan.hirestream.ai.matching;

import com.aryan.hirestream.ai.client.JobClient;
import com.aryan.hirestream.ai.client.RemoteLookups;
import com.aryan.hirestream.ai.gemini.EmbeddingTask;
import com.aryan.hirestream.ai.gemini.GeminiClient;
import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.common.enums.JobStatus;
import com.aryan.hirestream.common.exception.ServiceUnavailableException;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Semantic matching (the retrieval half of RAG): a resume or a job becomes a vector, and pgvector
 * returns the nearest job vectors. Unlike keyword search this finds "Spring Boot backend engineer"
 * for a resume that says "Java microservices developer".
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MatchService {

    public static final int MAX_LIMIT = 20;

    /** A job and how close it is, 0–100 (cosine similarity × 100). */
    public record JobMatch(JobResponse job, int matchPercent) {
    }

    private final RemoteLookups lookups;
    private final JobClient jobClient;
    private final GeminiClient gemini;
    private final EmbeddingStore store;
    private final MatchingProperties props;
    private final Clock clock;

    /** Jobs closest to the candidate's resume (their default one if resumeId is null). */
    public List<JobMatch> forResume(Long candidateId, Long resumeId, int limit) {
        ResumeResponse resume = resumeId == null ? lookups.defaultResume(candidateId) : lookups.ownResume(candidateId, resumeId);
        String text = EmbeddingText.resume(resume, LocalDate.now(clock));
        String hash = EmbeddingText.hash(props.embeddingModel(), props.dimensions(), text);
        float[] query = store.resumeVector(resume.id(), hash).orElseGet(() -> {
            float[] v = gemini.embed("matching.resume", props.embeddingModel(), props.dimensions(),
                    EmbeddingTask.RETRIEVAL_QUERY, List.of(text)).getFirst();
            store.upsertResume(resume.id(), hash, v);
            return v;
        });
        return nearest(query, clamp(limit), null);
    }

    /** Jobs closest to a visible job ("similar jobs" on the job page). */
    public List<JobMatch> similarTo(Long jobId, int limit) {
        JobResponse job = lookups.openJob(jobId);
        float[] vector = store.jobVector(jobId).orElseGet(() -> {
            // not indexed yet (published since the last sync): embed it now
            String text = EmbeddingText.job(job);
            float[] v = gemini.embed("matching.job", props.embeddingModel(), props.dimensions(),
                    EmbeddingTask.RETRIEVAL_DOCUMENT, List.of(text)).getFirst();
            store.upsertJob(jobId, EmbeddingText.hash(props.embeddingModel(), props.dimensions(), text), v);
            return v;
        });
        return nearest(vector, clamp(limit), jobId);
    }

    /**
     * Asks pgvector for a few extra hits, then checks each job is still visible right now
     * (the index can be up to one sync interval old), keeping pgvector's order.
     */
    List<JobMatch> nearest(float[] query, int limit, Long excludeJobId) {
        List<EmbeddingStore.Hit> hits = store.nearestJobs(query, limit * 2, excludeJobId);
        if (hits.isEmpty()) {
            return List.of();
        }
        Map<Long, JobResponse> jobs;
        try {
            jobs = jobClient.byIds(hits.stream().map(EmbeddingStore.Hit::jobId).toList()).stream()
                    .collect(Collectors.toMap(JobResponse::id, Function.identity()));
        } catch (FeignException e) {
            log.warn("job-service call failed: {}", e.getMessage());
            throw new ServiceUnavailableException("Job service is unavailable, try again later");
        }
        LocalDate today = LocalDate.now(clock);
        return hits.stream()
                .filter(h -> jobs.containsKey(h.jobId()) && visible(jobs.get(h.jobId()), today))
                .limit(limit)
                .map(h -> new JobMatch(jobs.get(h.jobId()), percent(h.similarity())))
                .toList();
    }

    static boolean visible(JobResponse job, LocalDate today) {
        return job.status() == JobStatus.OPEN && job.companyAllowed()
                && (job.applicationDeadline() == null || !job.applicationDeadline().isBefore(today));
    }

    static int percent(double similarity) {
        return (int) Math.round(Math.max(0, Math.min(1, similarity)) * 100);
    }

    private static int clamp(int limit) {
        return Math.clamp(limit, 1, MAX_LIMIT);
    }
}
