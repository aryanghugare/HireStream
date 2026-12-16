package com.aryan.hirestream.ai.gemini;

import com.aryan.hirestream.common.exception.ServiceUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Calls the Gemini REST API (generateContent) with plain RestClient: explicit timeouts, clear
 * error mapping, and one log line per call with latency and token counts (for cost numbers).
 * Every failure becomes a 503 for our caller; the raw Gemini error is only logged.
 */
@Component
@Slf4j
public class GeminiClient {

    private final GeminiProperties props;
    private final JsonMapper json;
    private final RestClient http;

    public GeminiClient(GeminiProperties props, JsonMapper json) {
        this.props = props;
        this.json = json;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(props.connectTimeout());
        factory.setReadTimeout(props.readTimeout());
        this.http = RestClient.builder().baseUrl(props.baseUrl()).requestFactory(factory).build();
    }

    public boolean isConfigured() {
        return props.configured();
    }

    public String model() {
        return props.model();
    }

    /**
     * Embeds texts in ONE batch call (batchEmbedContents). Vectors are scaled to length 1:
     * Gemini only normalises the full 3072-dimension output, and unit vectors make cosine
     * similarity a plain dot product.
     */
    public List<float[]> embed(String operation, String model, int dimensions, EmbeddingTask task, List<String> texts) {
        if (!props.configured()) {
            throw new ServiceUnavailableException("AI features are not configured on this server");
        }
        if (texts.isEmpty()) {
            return List.of();
        }
        List<Map<String, Object>> requests = texts.stream().map(t -> Map.<String, Object>of(
                "model", "models/" + model,
                "content", Map.of("parts", List.of(Map.of("text", t))),
                "taskType", task.name(),
                "outputDimensionality", dimensions)).toList();
        long started = System.nanoTime();
        String raw;
        try {
            raw = http.post()
                    .uri("/v1beta/models/{model}:batchEmbedContents", model)
                    .header("x-goog-api-key", props.apiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(json.writeValueAsString(Map.of("requests", requests)))
                    .retrieve()
                    .body(String.class);
        } catch (RestClientResponseException e) {
            log.warn("gemini op={} failed: HTTP {} {}", operation, e.getStatusCode().value(), e.getResponseBodyAsString());
            throw new ServiceUnavailableException(e.getStatusCode().value() == HttpStatus.TOO_MANY_REQUESTS.value()
                    ? "The AI is busy right now, please try again in a minute"
                    : "The AI request failed, please try again later");
        } catch (RestClientException e) {
            log.warn("gemini op={} timed out or could not connect: {}", operation, e.getMostSpecificCause().toString());
            throw new ServiceUnavailableException("The AI did not respond in time, please try again");
        }
        List<float[]> vectors = parseEmbeddings(raw, texts.size(), dimensions);
        log.info("gemini op={} model={} latencyMs={} texts={}", operation, model,
                (System.nanoTime() - started) / 1_000_000, texts.size());
        return vectors;
    }

    List<float[]> parseEmbeddings(String raw, int expected, int dimensions) {
        JsonNode embeddings;
        try {
            embeddings = json.readTree(raw).path("embeddings");
        } catch (JacksonException e) {
            throw new ServiceUnavailableException("The AI returned an unexpected answer, please try again");
        }
        if (!embeddings.isArray() || embeddings.size() != expected) {
            throw new ServiceUnavailableException("The AI returned an unexpected answer, please try again");
        }
        List<float[]> out = new java.util.ArrayList<>(expected);
        for (JsonNode e : embeddings) {
            JsonNode values = e.path("values");
            if (values.size() != dimensions) {
                throw new ServiceUnavailableException("The AI returned an unexpected answer, please try again");
            }
            float[] v = new float[dimensions];
            for (int i = 0; i < dimensions; i++) {
                v[i] = (float) values.get(i).asDouble();
            }
            out.add(normalize(v));
        }
        return out;
    }

    static float[] normalize(float[] v) {
        double sum = 0;
        for (float x : v) sum += x * x;
        if (sum == 0) return v;
        float inv = (float) (1 / Math.sqrt(sum));
        for (int i = 0; i < v.length; i++) v[i] *= inv;
        return v;
    }

    /** Free text (markdown or plain). */
    public String generateText(String operation, String systemInstruction, String prompt, GenerationOptions options) {
        return call(operation, systemInstruction, prompt, options, false);
    }

    /** JSON mode: Gemini must answer with JSON, which is read into {@code type}. */
    public <T> T generateJson(String operation, String systemInstruction, String prompt, Class<T> type,
                              GenerationOptions options) {
        String text = call(operation, systemInstruction, prompt, options, true);
        try {
            return json.readValue(stripCodeFence(text), type);
        } catch (JacksonException e) {
            log.warn("gemini op={} returned JSON that does not fit {}: {}", operation, type.getSimpleName(), e.getOriginalMessage());
            throw new ServiceUnavailableException("The AI returned an unexpected answer, please try again");
        }
    }

    private String call(String operation, String systemInstruction, String prompt, GenerationOptions options,
                        boolean jsonMode) {
        if (!props.configured()) {
            throw new ServiceUnavailableException("AI features are not configured on this server");
        }
        long started = System.nanoTime();
        String raw;
        try {
            raw = http.post()
                    .uri("/v1beta/models/{model}:generateContent", props.model())
                    .header("x-goog-api-key", props.apiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(json.writeValueAsString(requestBody(systemInstruction, prompt, options, jsonMode)))
                    .retrieve()
                    .body(String.class);
        } catch (RestClientResponseException e) {
            log.warn("gemini op={} failed: HTTP {} {}", operation, e.getStatusCode().value(), e.getResponseBodyAsString());
            throw new ServiceUnavailableException(e.getStatusCode().value() == HttpStatus.TOO_MANY_REQUESTS.value()
                    ? "The AI is busy right now, please try again in a minute"
                    : "The AI request failed, please try again later");
        } catch (ResourceAccessException e) {
            log.warn("gemini op={} timed out or could not connect: {}", operation, e.getMessage());
            throw new ServiceUnavailableException("The AI did not respond in time, please try again");
        } catch (RestClientException e) {
            // e.g. the read timeout hits while the body is still arriving: Spring then wraps the
            // SocketTimeoutException in a plain RestClientException, which would otherwise become a 500
            log.warn("gemini op={} failed while reading the answer: {}", operation, e.getMostSpecificCause().toString());
            throw new ServiceUnavailableException("The AI did not respond in time, please try again");
        }
        return extractText(operation, raw, (System.nanoTime() - started) / 1_000_000);
    }

    private Map<String, Object> requestBody(String systemInstruction, String prompt, GenerationOptions options,
                                            boolean jsonMode) {
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("temperature", options.temperature() != null ? options.temperature() : props.temperature());
        config.put("maxOutputTokens", options.maxOutputTokens() != null ? options.maxOutputTokens() : props.maxOutputTokens());
        if (jsonMode) {
            config.put("responseMimeType", "application/json");
        }
        if (props.thinkingBudget() != null) {
            config.put("thinkingConfig", Map.of("thinkingBudget", props.thinkingBudget()));
        }

        Map<String, Object> body = new LinkedHashMap<>();
        if (systemInstruction != null && !systemInstruction.isBlank()) {
            body.put("systemInstruction", Map.of("parts", List.of(Map.of("text", systemInstruction))));
        }
        body.put("contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", prompt)))));
        body.put("generationConfig", config);
        return body;
    }

    private String extractText(String operation, String raw, long latencyMs) {
        JsonNode root;
        try {
            root = json.readTree(raw);
        } catch (JacksonException e) {
            log.warn("gemini op={} sent a response that is not JSON", operation);
            throw new ServiceUnavailableException("The AI returned an unexpected answer, please try again");
        }
        JsonNode candidate = root.path("candidates").path(0);
        String finishReason = candidate.path("finishReason").asString("UNKNOWN");
        JsonNode usage = root.path("usageMetadata");
        log.info("gemini op={} model={} latencyMs={} inputTokens={} outputTokens={} finish={}",
                operation, props.model(), latencyMs, usage.path("promptTokenCount").asInt(0),
                usage.path("candidatesTokenCount").asInt(0), finishReason);

        StringBuilder text = new StringBuilder();
        for (JsonNode part : candidate.path("content").path("parts")) {
            text.append(part.path("text").asString(""));
        }
        if (text.isEmpty()) {
            // e.g. finishReason SAFETY, or the prompt itself was blocked (promptFeedback)
            log.warn("gemini op={} returned no text (finish={}, feedback={})", operation, finishReason, root.path("promptFeedback"));
            throw new ServiceUnavailableException("The AI could not answer this request");
        }
        if ("MAX_TOKENS".equals(finishReason)) {
            log.warn("gemini op={} hit the output token limit; answer may be cut off", operation);
        }
        return text.toString().trim();
    }

    /** Some models still wrap JSON in ```json ... ``` even in JSON mode. */
    static String stripCodeFence(String text) {
        String t = text.trim();
        if (t.startsWith("```")) {
            int firstNewline = t.indexOf('\n');
            int lastFence = t.lastIndexOf("```");
            if (firstNewline > 0 && lastFence > firstNewline) {
                return t.substring(firstNewline + 1, lastFence).trim();
            }
        }
        return t;
    }
}
