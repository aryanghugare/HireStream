package com.aryan.hirestream.gateway.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongFunction;

/**
 * Is this account still allowed in? A JWT stays valid until it expires (24 hours), so without this
 * check a user the admin suspended or deleted could keep using every service for up to a day.
 *
 * <p>The status comes from user-service and is cached per user for 30 seconds: a suspension takes
 * effect within 30 seconds, at the cost of one small call per active user per 30 seconds (not one
 * per request). If user-service cannot be reached, the last known status is used; a user never
 * seen before is let through, so a user-service outage does not take the whole site down.
 */
@Component
public class AccountStatusChecker {

    private static final Logger log = LoggerFactory.getLogger(AccountStatusChecker.class);

    static final String ACTIVE = "ACTIVE";
    /** user-service has no such user (404). */
    static final String MISSING = "MISSING";
    /** user-service could not be reached and nothing is cached for this user. */
    static final String UNKNOWN = "UNKNOWN";

    private static final long TTL_NANOS = Duration.ofSeconds(30).toNanos();
    private static final int MAX_CACHED_USERS = 50_000;

    private record Entry(String status, long loadedAt) {
    }

    private final LongFunction<String> fetchStatus;
    private final Map<Long, Entry> cache = new ConcurrentHashMap<>();

    @Autowired
    public AccountStatusChecker(LoadBalancerClient loadBalancer) {
        this(userServiceLookup(loadBalancer));
    }

    /** For tests: fetchStatus returns the status, MISSING for an unknown user, or throws if unreachable. */
    AccountStatusChecker(LongFunction<String> fetchStatus) {
        this.fetchStatus = fetchStatus;
    }

    /** ACTIVE, SUSPENDED, DELETED, INACTIVE, MISSING or UNKNOWN. */
    public String statusOf(long userId) {
        Entry cached = cache.get(userId);
        long now = System.nanoTime();
        if (cached != null && now - cached.loadedAt() < TTL_NANOS) {
            return cached.status();
        }
        String status;
        try {
            status = fetchStatus.apply(userId);
        } catch (RuntimeException e) {
            log.warn("user-service unreachable, using the last known status of user {}: {}", userId, e.getMessage());
            status = cached == null ? UNKNOWN : cached.status();
        }
        if (cache.size() >= MAX_CACHED_USERS) {
            cache.clear();   // crude but bounded; entries are cheap to reload
        }
        cache.put(userId, new Entry(status, now));   // also after a failure: retry in 30s, not on every request
        return status;
    }

    public boolean isAllowed(String status) {
        return ACTIVE.equals(status) || UNKNOWN.equals(status);
    }

    private static LongFunction<String> userServiceLookup(LoadBalancerClient loadBalancer) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(1));
        factory.setReadTimeout(Duration.ofSeconds(2));
        RestClient http = RestClient.builder().requestFactory(factory).build();
        return userId -> {
            ServiceInstance instance = loadBalancer.choose("user-service");
            if (instance == null) {
                throw new IllegalStateException("no user-service instance registered");
            }
            try {
                // /internal is not routed by the gateway; this is a direct service-to-service call
                Map<?, ?> user = http.get().uri(instance.getUri() + "/internal/users/{id}", userId)
                        .retrieve().body(Map.class);
                Object status = user == null ? null : user.get("status");
                return status == null ? MISSING : status.toString();
            } catch (HttpClientErrorException.NotFound e) {
                return MISSING;
            }
        };
    }
}
