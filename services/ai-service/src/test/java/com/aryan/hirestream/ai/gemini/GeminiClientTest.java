package com.aryan.hirestream.ai.gemini;

import com.aryan.hirestream.common.exception.ServiceUnavailableException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

/** Runs GeminiClient against a tiny local HTTP server that plays Gemini. */
class GeminiClientTest {

    record Answer(String name, int score) {
    }

    private final JsonMapper json = JsonMapper.builder().build();
    private HttpServer server;
    private final AtomicInteger status = new AtomicInteger(200);
    private final AtomicReference<String> body = new AtomicReference<>("{}");
    private final AtomicInteger delayMillis = new AtomicInteger(0);
    private final AtomicReference<String> lastPath = new AtomicReference<>();
    private final AtomicReference<String> lastKey = new AtomicReference<>();
    private final AtomicReference<String> lastRequest = new AtomicReference<>();
    private final AtomicInteger calls = new AtomicInteger();

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            calls.incrementAndGet();
            lastPath.set(exchange.getRequestURI().getPath());
            lastKey.set(exchange.getRequestHeaders().getFirst("x-goog-api-key"));
            lastRequest.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            try {
                Thread.sleep(delayMillis.get());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            byte[] out = body.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status.get(), out.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(out);
            } catch (IOException ignored) {
                // client gave up (timeout test)
            }
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private GeminiClient client(String apiKey) {
        return new GeminiClient(new GeminiProperties(apiKey, "test-model",
                "http://127.0.0.1:" + server.getAddress().getPort(), 0.7, 2048, 0,
                Duration.ofSeconds(1), Duration.ofMillis(400)), json);
    }

    private static String textAnswer(String text) {
        return """
                {"candidates":[{"content":{"parts":[{"text":%s}]},"finishReason":"STOP"}],
                 "usageMetadata":{"promptTokenCount":10,"candidatesTokenCount":5}}
                """.formatted(JsonMapper.builder().build().writeValueAsString(text));
    }

    @Test
    void generateJson_readsTheAnswer_andSendsKeyModelAndJsonMode() {
        body.set(textAnswer("{\"name\": \"Java\", \"score\": 80}"));

        Answer a = client("secret").generateJson("test", "system", "prompt", Answer.class, GenerationOptions.of(0.1, 100));

        assertThat(a).isEqualTo(new Answer("Java", 80));
        assertThat(lastPath.get()).isEqualTo("/v1beta/models/test-model:generateContent");
        assertThat(lastKey.get()).isEqualTo("secret");
        JsonNode sent = json.readTree(lastRequest.get());
        assertThat(sent.path("generationConfig").path("responseMimeType").asString()).isEqualTo("application/json");
        assertThat(sent.path("generationConfig").path("temperature").asDouble()).isEqualTo(0.1);
        assertThat(sent.path("generationConfig").path("thinkingConfig").path("thinkingBudget").asInt()).isZero();
        assertThat(sent.path("systemInstruction").path("parts").path(0).path("text").asString()).isEqualTo("system");
    }

    @Test
    void generateJson_acceptsAnswerWrappedInCodeFence() {
        body.set(textAnswer("```json\n{\"name\": \"Kafka\", \"score\": 55}\n```"));
        assertThat(client("k").generateJson("t", null, "p", Answer.class, GenerationOptions.defaults()))
                .isEqualTo(new Answer("Kafka", 55));
    }

    @Test
    void generateJson_answerOfWrongShape_is503() {
        body.set(textAnswer("[1, 2, 3]"));
        assertThatThrownBy(() -> client("k").generateJson("t", null, "p", Answer.class, GenerationOptions.defaults()))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasMessageContaining("unexpected answer");
    }

    @Test
    void notConfigured_is503_withoutCallingGemini() {
        assertThatThrownBy(() -> client("").generateText("t", null, "p", GenerationOptions.defaults()))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasMessageContaining("not configured");
        assertThat(calls.get()).isZero();
    }

    @Test
    void rateLimitedByGoogle_isBusy503() {
        status.set(429);
        body.set("{\"error\":{\"message\":\"quota\"}}");
        assertThatThrownBy(() -> client("k").generateText("t", null, "p", GenerationOptions.defaults()))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasMessageContaining("busy");
    }

    @Test
    void serverError_is503_notA500() {
        status.set(500);
        assertThatThrownBy(() -> client("k").generateText("t", null, "p", GenerationOptions.defaults()))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasMessageContaining("request failed");
    }

    @Test
    void slowAnswer_timesOutAs503() {
        delayMillis.set(1500);
        body.set(textAnswer("late"));
        assertThatThrownBy(() -> client("k").generateText("t", null, "p", GenerationOptions.defaults()))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasMessageContaining("did not respond in time");
    }

    @Test
    void blockedAnswerWithNoText_is503() {
        body.set("{\"candidates\":[{\"finishReason\":\"SAFETY\"}]}");
        assertThatThrownBy(() -> client("k").generateText("t", null, "p", GenerationOptions.defaults()))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasMessageContaining("could not answer");
    }

    @Test
    void embed_sendsOneBatch_andReturnsUnitVectors() {
        body.set("{\"embeddings\":[{\"values\":[3,4,0]},{\"values\":[0,0,2]}]}");

        List<float[]> vectors = client("k").embed("t", "emb-model", 3, EmbeddingTask.RETRIEVAL_QUERY, List.of("a", "b"));

        assertThat(calls.get()).isEqualTo(1);
        assertThat(lastPath.get()).isEqualTo("/v1beta/models/emb-model:batchEmbedContents");
        JsonNode first = json.readTree(lastRequest.get()).path("requests").path(0);
        assertThat(first.path("taskType").asString()).isEqualTo("RETRIEVAL_QUERY");
        assertThat(first.path("outputDimensionality").asInt()).isEqualTo(3);
        assertThat(first.path("model").asString()).isEqualTo("models/emb-model");
        assertThat(vectors.get(0)[0]).isCloseTo(0.6f, within(1e-6f));
        assertThat(vectors.get(0)[1]).isCloseTo(0.8f, within(1e-6f));
        assertThat(vectors.get(1)[2]).isCloseTo(1f, within(1e-6f));
    }

    @Test
    void embed_wrongNumberOfVectors_is503() {
        body.set("{\"embeddings\":[{\"values\":[1,0,0]}]}");
        assertThatThrownBy(() -> client("k").embed("t", "m", 3, EmbeddingTask.RETRIEVAL_DOCUMENT, List.of("a", "b")))
                .isInstanceOf(ServiceUnavailableException.class);
    }

    @Test
    void embed_wrongVectorSize_is503() {
        body.set("{\"embeddings\":[{\"values\":[1,0]}]}");
        assertThatThrownBy(() -> client("k").embed("t", "m", 3, EmbeddingTask.RETRIEVAL_DOCUMENT, List.of("a")))
                .isInstanceOf(ServiceUnavailableException.class);
    }

    @Test
    void embed_noTexts_makesNoCall() {
        assertThat(client("k").embed("t", "m", 3, EmbeddingTask.RETRIEVAL_DOCUMENT, List.of())).isEmpty();
        assertThat(calls.get()).isZero();
    }

    @Test
    void stripCodeFence_leavesPlainJsonAlone() {
        assertThat(GeminiClient.stripCodeFence("  {\"a\":1} ")).isEqualTo("{\"a\":1}");
        assertThat(GeminiClient.stripCodeFence("```\n{\"a\":1}\n```")).isEqualTo("{\"a\":1}");
    }
}
