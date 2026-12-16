package com.aryan.hirestream.ai.matching;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/** Settings for semantic job matching (config-repo/ai-service.yml, hirestream.ai.matching). */
@ConfigurationProperties("hirestream.ai.matching")
public record MatchingProperties(
        @DefaultValue("gemini-embedding-001") String embeddingModel,
        @DefaultValue("768") int dimensions,
        @DefaultValue("10m") Duration syncInterval,
        @DefaultValue("20s") Duration syncInitialDelay
) {
}
