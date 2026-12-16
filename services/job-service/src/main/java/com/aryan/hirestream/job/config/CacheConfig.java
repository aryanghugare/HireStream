package com.aryan.hirestream.job.config;

import com.aryan.hirestream.common.dto.JobCategoryResponse;
import com.aryan.hirestream.common.dto.JobSkillResponse;
import com.aryan.hirestream.common.dto.JobTagResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;

/**
 * Redis cache for the metadata lists every page loads (categories, skills, tags). They change only
 * when an admin edits them, and every edit clears the cache, so the TTL is just a safety net.
 *
 * <p>Each cache stores JSON with its exact type (no class names inside the JSON). If Redis is down,
 * reads and writes of the cache are skipped and the database answers instead.
 */
@Configuration
@EnableCaching
public class CacheConfig implements CachingConfigurer {

    public static final String CATEGORIES = "job-categories";
    public static final String SKILLS = "job-skills";
    public static final String TAGS = "job-tags";

    private static final Logger log = LoggerFactory.getLogger(CacheConfig.class);
    private static final Duration TTL = Duration.ofHours(1);

    @Bean
    RedisCacheManagerBuilderCustomizer metadataCaches(JsonMapper jsonMapper) {
        return builder -> builder.transactionAware()
                .withCacheConfiguration(CATEGORIES, listOf(jsonMapper, JobCategoryResponse.class))
                .withCacheConfiguration(SKILLS, listOf(jsonMapper, JobSkillResponse.class))
                .withCacheConfiguration(TAGS, listOf(jsonMapper, JobTagResponse.class));
    }

    private static RedisCacheConfiguration listOf(JsonMapper mapper, Class<?> element) {
        JavaType type = mapper.getTypeFactory().constructCollectionType(List.class, element);
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(TTL)
                .prefixCacheNameWith("hirestream:")
                .disableCachingNullValues()
                .serializeValuesWith(SerializationPair.fromSerializer(new JacksonJsonRedisSerializer<>(mapper, type)));
    }

    /** Redis problems never fail a request: log and fall back to the database. */
    @Override
    public CacheErrorHandler errorHandler() {
        return new CacheErrorHandler() {
            @Override
            public void handleCacheGetError(RuntimeException e, Cache cache, Object key) {
                log.warn("cache {} read skipped: {}", cache.getName(), e.getMessage());
            }

            @Override
            public void handleCachePutError(RuntimeException e, Cache cache, Object key, Object value) {
                log.warn("cache {} write skipped: {}", cache.getName(), e.getMessage());
            }

            @Override
            public void handleCacheEvictError(RuntimeException e, Cache cache, Object key) {
                log.warn("cache {} evict failed: {}", cache.getName(), e.getMessage());
            }

            @Override
            public void handleCacheClearError(RuntimeException e, Cache cache) {
                log.warn("cache {} clear failed: {}", cache.getName(), e.getMessage());
            }
        };
    }
}
