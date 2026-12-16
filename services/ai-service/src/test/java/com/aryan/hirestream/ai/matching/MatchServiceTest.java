package com.aryan.hirestream.ai.matching;

import com.aryan.hirestream.ai.Fixtures;
import com.aryan.hirestream.ai.client.JobClient;
import com.aryan.hirestream.ai.client.RemoteLookups;
import com.aryan.hirestream.ai.gemini.EmbeddingTask;
import com.aryan.hirestream.ai.gemini.GeminiClient;
import com.aryan.hirestream.ai.matching.MatchService.JobMatch;
import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.common.enums.CompanyStatus;
import com.aryan.hirestream.common.enums.JobStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MatchServiceTest {

    private static final float[] VEC = {1f, 0f};

    private RemoteLookups lookups;
    private JobClient jobClient;
    private GeminiClient gemini;
    private EmbeddingStore store;
    private MatchService service;

    @BeforeEach
    void setUp() {
        lookups = mock(RemoteLookups.class);
        jobClient = mock(JobClient.class);
        gemini = mock(GeminiClient.class);
        store = mock(EmbeddingStore.class);
        service = new MatchService(lookups, jobClient, gemini, store,
                new MatchingProperties("emb", 2, Duration.ofMinutes(10), Duration.ofSeconds(20)),
                Clock.fixed(Instant.parse("2026-12-16T06:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void forResume_usesCachedVector_withoutCallingGemini() {
        ResumeResponse resume = Fixtures.resume(3, "Java");
        when(lookups.defaultResume(7L)).thenReturn(resume);
        when(store.resumeVector(eq(3L), anyString())).thenReturn(Optional.of(VEC));
        when(store.nearestJobs(VEC, 10, null)).thenReturn(List.of(new EmbeddingStore.Hit(1, 0.81)));
        when(jobClient.byIds(List.of(1L))).thenReturn(List.of(Fixtures.job(1, "Java Developer")));

        List<JobMatch> matches = service.forResume(7L, null, 5);

        assertThat(matches).extracting(m -> m.job().title(), JobMatch::matchPercent).containsExactly(
                org.assertj.core.groups.Tuple.tuple("Java Developer", 81));
        verifyNoInteractions(gemini);
    }

    @Test
    void forResume_embedsAndStoresWhenResumeChanged() {
        ResumeResponse resume = Fixtures.resume(3, "Java");
        when(lookups.ownResume(7L, 3L)).thenReturn(resume);
        when(store.resumeVector(eq(3L), anyString())).thenReturn(Optional.empty());
        when(gemini.embed(anyString(), eq("emb"), eq(2), eq(EmbeddingTask.RETRIEVAL_QUERY), anyList())).thenReturn(List.of(VEC));
        when(store.nearestJobs(any(), anyInt(), any())).thenReturn(List.of());

        assertThat(service.forResume(7L, 3L, 5)).isEmpty();
        verify(store).upsertResume(eq(3L), anyString(), eq(VEC));
    }

    @Test
    void nearest_dropsJobsNoLongerVisible_keepsOrder_andLimits() {
        LocalDate yesterday = LocalDate.of(2026, 12, 15);
        when(store.nearestJobs(VEC, 4, null)).thenReturn(List.of(
                new EmbeddingStore.Hit(1, 0.9), new EmbeddingStore.Hit(2, 0.85), new EmbeddingStore.Hit(3, 0.8),
                new EmbeddingStore.Hit(4, 0.75), new EmbeddingStore.Hit(5, 0.7)));
        when(jobClient.byIds(anyList())).thenReturn(List.of(
                Fixtures.job(1, "Closed", JobStatus.CLOSED, CompanyStatus.ACTIVE, null),
                Fixtures.job(2, "Suspended co", JobStatus.OPEN, CompanyStatus.SUSPENDED, null),
                Fixtures.job(3, "Expired", JobStatus.OPEN, CompanyStatus.ACTIVE, yesterday),
                Fixtures.job(4, "Good A"),
                Fixtures.job(5, "Good B")));
        // job 6 deleted: not returned by job-service at all

        List<JobMatch> matches = service.nearest(VEC, 2, null);

        assertThat(matches).extracting(m -> m.job().title()).containsExactly("Good A", "Good B");
    }

    @Test
    void similarTo_excludesTheJobItself_andEmbedsIfNotIndexedYet() {
        when(lookups.openJob(9L)).thenReturn(Fixtures.job(9, "Kafka Engineer", "Kafka"));
        when(store.jobVector(9L)).thenReturn(Optional.empty());
        when(gemini.embed(anyString(), anyString(), anyInt(), eq(EmbeddingTask.RETRIEVAL_DOCUMENT), anyList())).thenReturn(List.of(VEC));
        when(store.nearestJobs(VEC, 6, 9L)).thenReturn(List.of());

        service.similarTo(9L, 3);

        verify(store).upsertJob(eq(9L), anyString(), eq(VEC));
        verify(store).nearestJobs(VEC, 6, 9L);
    }

    @Test
    void limitIsCappedAt20() {
        when(lookups.defaultResume(7L)).thenReturn(Fixtures.resume(3));
        when(store.resumeVector(anyLong(), anyString())).thenReturn(Optional.of(VEC));
        when(store.nearestJobs(any(), anyInt(), any())).thenReturn(List.of());
        service.forResume(7L, null, 500);
        verify(store).nearestJobs(VEC, 40, null);
    }

    @Test
    void percent_isRoundedAndKeptBetween0And100() {
        assertThat(MatchService.percent(0.876)).isEqualTo(88);
        assertThat(MatchService.percent(-0.2)).isZero();
        assertThat(MatchService.percent(1.0000001)).isEqualTo(100);
    }
}
