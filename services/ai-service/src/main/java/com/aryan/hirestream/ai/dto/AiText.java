package com.aryan.hirestream.ai.dto;

import java.time.Instant;

/** Free-text AI answer (markdown or plain text). */
public record AiText(String content, Instant generatedAt) {

    public static AiText of(String content) {
        return new AiText(content, Instant.now());
    }
}
