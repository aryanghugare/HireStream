package com.aryan.hirestream.ai.matching;

import com.aryan.hirestream.ai.Fixtures;
import com.aryan.hirestream.ai.client.JobClient;
import com.aryan.hirestream.ai.gemini.EmbeddingTask;
import com.aryan.hirestream.ai.gemini.GeminiClient;
import com.aryan.hirestream.common.dto.JobResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class JobIndexerTest {

    private JobClient jobClient;
    private GeminiClient gemini;
    private EmbeddingStore store;
    private JobIndexer indexer;
    private final MatchingProperties props = new MatchingProperties("emb", 2, Duration.ofMinutes(10), Duration.ofSeconds(20));

    @BeforeEach
    void setUp() {
        jobClient = mock(JobClient.class);
        gemini = mock(GeminiClient.class);
        store = mock(EmbeddingStore.class);
        indexer = new JobIndexer(jobClient, gemini, store, props);
        when(gemini.isConfigured()).thenReturn(true);
        when(gemini.embed(anyString(), anyString(), anyInt(), any(), anyList())).thenAnswer(inv -> {
            List<String> texts = inv.getArgument(4);
            return texts.stream().map(t -> new float[]{1f, 0f}).toList();
        });
    }

    private static String hashOf(JobResponse job) {
        return EmbeddingText.hash("emb", 2, EmbeddingText.job(job));
    }

    @Test
    void embedsOnlyNewOrChangedJobs_andRemovesOnesNoLongerVisible() {
        JobResponse same = Fixtures.job(1, "Unchanged");
        JobResponse edited = Fixtures.job(2, "Edited title");
        JobResponse added = Fixtures.job(3, "New job");
        when(jobClient.visible(0, JobIndexer.PAGE_SIZE)).thenReturn(List.of(same, edited, added));
        when(store.jobHashes()).thenReturn(Map.of(1L, hashOf(same), 2L, "old-hash", 99L, "closed-job"));
        when(store.countJobs()).thenReturn(3);

        JobIndexer.SyncResult r = indexer.sync();

        verify(store, never()).upsertJob(eq(1L), anyString(), any());
        verify(store).upsertJob(eq(2L), eq(hashOf(edited)), any());
        verify(store).upsertJob(eq(3L), eq(hashOf(added)), any());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<Long>> keep = ArgumentCaptor.forClass(Collection.class);
        verify(store).deleteJobsNotIn(keep.capture());
        assertThat(keep.getValue()).containsExactlyInAnyOrder(1L, 2L, 3L);
        verify(gemini).embed(anyString(), eq("emb"), eq(2), eq(EmbeddingTask.RETRIEVAL_DOCUMENT), eq(List.of(
                EmbeddingText.job(edited), EmbeddingText.job(added))));
        assertThat(r.visible()).isEqualTo(3);
        assertThat(r.embedded()).isEqualTo(2);
    }

    @Test
    void nothingChanged_makesNoGeminiCall() {
        JobResponse job = Fixtures.job(1, "Same");
        when(jobClient.visible(0, JobIndexer.PAGE_SIZE)).thenReturn(List.of(job));
        when(store.jobHashes()).thenReturn(Map.of(1L, hashOf(job)));

        assertThat(indexer.sync().embedded()).isZero();
        verify(gemini, never()).embed(anyString(), anyString(), anyInt(), any(), anyList());
    }

    @Test
    void readsAllPages_andEmbedsInBatchesOf50() {
        List<JobResponse> page0 = new ArrayList<>(IntStream.range(0, 50).mapToObj(i -> Fixtures.job(i, "Job " + i)).toList());
        List<JobResponse> page1 = IntStream.range(50, 70).mapToObj(i -> Fixtures.job(i, "Job " + i)).toList();
        when(jobClient.visible(0, 50)).thenReturn(page0);
        when(jobClient.visible(1, 50)).thenReturn(page1);
        when(store.jobHashes()).thenReturn(Map.of());

        assertThat(indexer.sync().embedded()).isEqualTo(70);
        verify(jobClient, never()).visible(eq(2), anyInt());
        verify(gemini, times(2)).embed(anyString(), anyString(), anyInt(), any(), anyList());
    }

    @Test
    void scheduledRun_doesNothingWithoutApiKey() {
        when(gemini.isConfigured()).thenReturn(false);
        indexer.scheduledSync();
        verifyNoInteractions(jobClient, store);
    }

    @Test
    void scheduledRun_survivesFailures() {
        when(jobClient.visible(anyInt(), anyInt())).thenThrow(new IllegalStateException("job-service down"));
        indexer.scheduledSync();   // logged, not thrown: the next run tries again
        verify(store, never()).deleteJobsNotIn(any());
    }

    @Test
    void contentHash_changesWithTextModelAndSize() {
        String h = EmbeddingText.hash("m", 768, "text");
        assertThat(h).hasSize(64).isEqualTo(EmbeddingText.hash("m", 768, "text"));
        assertThat(h).isNotEqualTo(EmbeddingText.hash("m", 768, "text!"))
                .isNotEqualTo(EmbeddingText.hash("m2", 768, "text"))
                .isNotEqualTo(EmbeddingText.hash("m", 256, "text"));
    }

    @Test
    void vectorText_roundTrips() {
        float[] v = {0.25f, -1.5f, 3e-5f};
        String literal = EmbeddingStore.literal(v);
        assertThat(literal).startsWith("[").endsWith("]");
        assertThat(EmbeddingStore.parse(literal)).containsExactly(v);
    }
}
