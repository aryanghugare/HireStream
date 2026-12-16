package com.aryan.hirestream.gateway.ratelimit;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Requests allowed per minute (config-repo/api-gateway.yml, hirestream.rate-limit). */
@ConfigurationProperties("hirestream.rate-limit")
public record RateLimitProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("20") int authPerMinute,
        @DefaultValue("30") int aiPerMinute,
        @DefaultValue("300") int apiPerMinute
) {
}
