package com.aryan.hirestream.gateway.ratelimit;

import com.aryan.hirestream.gateway.security.AuthFilters;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.function.ServerRequest;

import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * Fixed-window rate limiting in Redis: one counter per (bucket, client, minute) that expires with
 * its window. INCR and PEXPIRE run in one Lua script, so counting is atomic across gateway
 * instances and a counter can never be left without an expiry.
 *
 * <p>Fails open: if Redis is slow or down the request goes through (a warning is logged), because
 * a rate limiter must not take the whole site down.
 */
@Component
public class RateLimiter {

    private static final Logger log = LoggerFactory.getLogger(RateLimiter.class);
    static final long WINDOW_MILLIS = 60_000;

    /** Which limit a route uses. AUTH counts per client IP; AI and API per signed-in user. */
    public enum Bucket { AUTH, AI, API }

    static final RedisScript<Long> INCREMENT = RedisScript.of("""
            local count = redis.call('INCR', KEYS[1])
            if count == 1 then redis.call('PEXPIRE', KEYS[1], ARGV[1]) end
            return count
            """, Long.class);

    private final StringRedisTemplate redis;
    private final RateLimitProperties props;
    private final Clock clock;

    @Autowired
    public RateLimiter(StringRedisTemplate redis, RateLimitProperties props) {
        this(redis, props, Clock.systemUTC());
    }

    RateLimiter(StringRedisTemplate redis, RateLimitProperties props, Clock clock) {
        this.redis = redis;
        this.props = props;
        this.clock = clock;
    }

    /** A "before" filter for a route; must run after authenticate() for the per-user buckets. */
    public Function<ServerRequest, ServerRequest> filter(Bucket bucket) {
        return request -> {
            String client = bucket == Bucket.AUTH
                    ? request.servletRequest().getRemoteAddr()
                    : request.headers().firstHeader(AuthFilters.USER_ID);
            check(bucket, client);
            return request;
        };
    }

    /**
     * Counts one request and throws when the caller is over the limit.
     * Client IP = the TCP peer: X-Forwarded-For is ignored because clients can set it to anything
     * (behind a trusted proxy, turn on server.forward-headers-strategy).
     */
    void check(Bucket bucket, String client) {
        if (!props.enabled() || client == null) {
            return;
        }
        long now = clock.millis();
        long window = now / WINDOW_MILLIS;
        String key = "rl:" + bucket.name().toLowerCase(Locale.ROOT) + ":" + client + ":" + window;
        Long count;
        try {
            count = redis.execute(INCREMENT, List.of(key), String.valueOf(WINDOW_MILLIS));
        } catch (DataAccessException e) {
            log.warn("rate limit not checked, Redis unavailable: {}", e.getMostSpecificCause().getMessage());
            return;
        }
        if (count != null && count > limitOf(bucket)) {
            long retryAfter = Math.max(1, ((window + 1) * WINDOW_MILLIS - now + 999) / 1000);
            throw new TooManyRequestsException(retryAfter, bucket == Bucket.AUTH
                    ? "Too many attempts, please wait a minute and try again"
                    : "Too many requests, please try again in " + retryAfter + " seconds");
        }
    }

    int limitOf(Bucket bucket) {
        return switch (bucket) {
            case AUTH -> props.authPerMinute();
            case AI -> props.aiPerMinute();
            case API -> props.apiPerMinute();
        };
    }
}
