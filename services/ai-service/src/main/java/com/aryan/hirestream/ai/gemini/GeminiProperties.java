package com.aryan.hirestream.ai.gemini;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Gemini settings from config-repo/ai-service.yml. The API key only ever comes from the
 * GEMINI_API_KEY environment variable (the reference had its key in the config file).
 *
 * @param thinkingBudget null = model default; 0 = no thinking tokens (cheaper, faster)
 */
@ConfigurationProperties("hirestream.ai.gemini")
public record GeminiProperties(
        String apiKey,
        @DefaultValue("gemini-2.5-flash") String model,
        @DefaultValue("https://generativelanguage.googleapis.com") String baseUrl,
        @DefaultValue("0.7") double temperature,
        @DefaultValue("2048") int maxOutputTokens,
        Integer thinkingBudget,
        @DefaultValue("5s") Duration connectTimeout,
        @DefaultValue("30s") Duration readTimeout
) {

    public boolean configured() {
        return apiKey != null && !apiKey.isBlank();
    }
}
