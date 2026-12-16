package com.aryan.hirestream.gateway.ratelimit;

import com.aryan.hirestream.gateway.ratelimit.RateLimiter.Bucket;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RateLimiterTest {

    // 20 seconds into a minute window
    private static final Instant NOW = Instant.parse("2026-12-16T10:15:20Z");

    private StringRedisTemplate redis;

    @BeforeEach
    void setUp() {
        redis = mock(StringRedisTemplate.class);
    }

    private RateLimiter limiter(boolean enabled) {
        return new RateLimiter(redis, new RateLimitProperties(enabled, 20, 30, 300), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @SuppressWarnings("unchecked")
    private void redisCountIs(long count) {
        when(redis.execute(any(RedisScript.class), anyList(), any(Object[].class))).thenReturn(count);
    }

    @Test
    void underOrAtTheLimit_passes() {
        redisCountIs(30);
        assertThatCode(() -> limiter(true).check(Bucket.AI, "7")).doesNotThrowAnyException();
    }

    @Test
    void overTheLimit_throws429WithSecondsLeftInTheWindow() {
        redisCountIs(31);
        assertThatThrownBy(() -> limiter(true).check(Bucket.AI, "7"))
                .isInstanceOf(TooManyRequestsException.class)
                .satisfies(e -> assertThat(((TooManyRequestsException) e).retryAfterSeconds()).isEqualTo(40));
    }

    @Test
    void eachBucketHasItsOwnLimit() {
        RateLimiter l = limiter(true);
        assertThat(l.limitOf(Bucket.AUTH)).isEqualTo(20);
        assertThat(l.limitOf(Bucket.AI)).isEqualTo(30);
        assertThat(l.limitOf(Bucket.API)).isEqualTo(300);
        redisCountIs(21);
        assertThatThrownBy(() -> l.check(Bucket.AUTH, "1.2.3.4")).hasMessageContaining("Too many attempts");
        assertThatCode(() -> l.check(Bucket.API, "7")).doesNotThrowAnyException();
    }

    @Test
    @SuppressWarnings("unchecked")
    void counterKey_isPerBucketClientAndMinute_withOneMinuteExpiry() {
        redisCountIs(1);
        limiter(true).check(Bucket.AUTH, "1.2.3.4");
        long window = NOW.toEpochMilli() / 60_000;
        verify(redis).execute(eq(RateLimiter.INCREMENT), eq(List.of("rl:auth:1.2.3.4:" + window)), eq(new Object[]{"60000"}));
    }

    @Test
    @SuppressWarnings("unchecked")
    void redisDown_failsOpen() {
        when(redis.execute(any(RedisScript.class), anyList(), any(Object[].class)))
                .thenThrow(new RedisConnectionFailureException("down"));
        assertThatCode(() -> limiter(true).check(Bucket.AI, "7")).doesNotThrowAnyException();
    }

    @Test
    void disabled_orNoClient_skipsRedis() {
        limiter(false).check(Bucket.AI, "7");
        limiter(true).check(Bucket.AI, null);
        verifyNoInteractions(redis);
    }
}
