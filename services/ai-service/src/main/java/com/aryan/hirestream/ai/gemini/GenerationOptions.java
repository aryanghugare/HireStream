package com.aryan.hirestream.ai.gemini;

/**
 * Per-call settings. A null field means "use the configured default".
 * The reference's generateText(..., temperature, maxTokens) silently ignored both arguments.
 */
public record GenerationOptions(Double temperature, Integer maxOutputTokens) {

    public static GenerationOptions defaults() {
        return new GenerationOptions(null, null);
    }

    public static GenerationOptions of(double temperature, int maxOutputTokens) {
        return new GenerationOptions(temperature, maxOutputTokens);
    }
}
