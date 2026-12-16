package com.aryan.hirestream.ai.matching;

import com.aryan.hirestream.ai.client.JobClient;
import com.aryan.hirestream.ai.gemini.EmbeddingTask;
import com.aryan.hirestream.ai.gemini.GeminiClient;
import com.aryan.hirestream.common.dto.JobResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Keeps job_embedding in step with the jobs seekers can see. Runs shortly after start and then
 * every few minutes: embeds new or edited jobs (in batches) and drops jobs that are no longer
 * visible. Pulling the list is simpler and self-healing compared with listening to job events:
 * a missed run is fixed by the next one.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JobIndexer {

    static final int PAGE_SIZE = 50;
    static final int MAX_PAGES = 200;        // 10 000 jobs: far above what this project holds
    static final int EMBED_BATCH = 50;

    public record SyncResult(int visible, int embedded, int removed, int indexed) {
    }

    private final JobClient jobClient;
    private final GeminiClient gemini;
    private final EmbeddingStore store;
    private final MatchingProperties props;
    private final ReentrantLock running = new ReentrantLock();

    @Scheduled(initialDelayString = "${hirestream.ai.matching.sync-initial-delay:PT20S}",
               fixedDelayString = "${hirestream.ai.matching.sync-interval:PT10M}")
    public void scheduledSync() {
        if (!gemini.isConfigured()) {
            return;                           // no key: matching is off, nothing to index
        }
        try {
            sync();
        } catch (RuntimeException e) {
            log.warn("job index sync failed, will retry next run: {}", e.getMessage());
        }
    }

    /** One full pass. If a pass is already running (scheduled + admin "reindex"), waits for it. */
    public SyncResult sync() {
        running.lock();
        try {
            Map<Long, JobResponse> visible = new LinkedHashMap<>();
            for (int page = 0; page < MAX_PAGES; page++) {
                List<JobResponse> batch = jobClient.visible(page, PAGE_SIZE);
                batch.forEach(j -> visible.put(j.id(), j));
                if (batch.size() < PAGE_SIZE) break;
            }

            Map<Long, String> known = store.jobHashes();
            List<JobResponse> changed = new ArrayList<>();
            List<String> texts = new ArrayList<>();
            List<String> hashes = new ArrayList<>();
            for (JobResponse job : visible.values()) {
                String text = EmbeddingText.job(job);
                String hash = EmbeddingText.hash(props.embeddingModel(), props.dimensions(), text);
                if (!hash.equals(known.get(job.id()))) {
                    changed.add(job);
                    texts.add(text);
                    hashes.add(hash);
                }
            }

            for (int from = 0; from < changed.size(); from += EMBED_BATCH) {
                int to = Math.min(from + EMBED_BATCH, changed.size());
                List<float[]> vectors = gemini.embed("matching.index-jobs", props.embeddingModel(), props.dimensions(),
                        EmbeddingTask.RETRIEVAL_DOCUMENT, texts.subList(from, to));
                for (int i = from; i < to; i++) {
                    store.upsertJob(changed.get(i).id(), hashes.get(i), vectors.get(i - from));
                }
            }
            int removed = store.deleteJobsNotIn(visible.keySet());
            SyncResult result = new SyncResult(visible.size(), changed.size(), removed, store.countJobs());
            log.info("job index sync: visible={} embedded={} removed={} indexed={}",
                    result.visible(), result.embedded(), result.removed(), result.indexed());
            return result;
        } finally {
            running.unlock();
        }
    }
}
