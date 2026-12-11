package com.aryan.hirestream.gateway.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.function.ServerRequest;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthFiltersTest {

    private static final String SECRET = "test-secret-that-is-definitely-longer-than-32-bytes";
    private static final SecretKey KEY = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));

    /** user id -> status as user-service would report it; changed by tests. */
    private final Map<Long, String> statuses = new HashMap<>(Map.of(42L, "ACTIVE"));
    private boolean userServiceDown;

    private final AuthFilters filters = new AuthFilters(new JwtService(SECRET), new AccountStatusChecker(id -> {
        if (userServiceDown) throw new IllegalStateException("down");
        return statuses.getOrDefault(id, AccountStatusChecker.MISSING);
    }));

    private static String token(String role, long expiresInMs, SecretKey key) {
        return Jwts.builder()
                .subject("42")
                .claim("email", "aryan@example.com")
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiresInMs))
                .signWith(key)
                .compact();
    }

    private static ServerRequest request(String authorization, String spoofedUserId) {
        MockHttpServletRequest servlet = new MockHttpServletRequest("GET", "/api/jobs");
        if (authorization != null) servlet.addHeader("Authorization", authorization);
        if (spoofedUserId != null) servlet.addHeader(AuthFilters.USER_ID, spoofedUserId);
        return ServerRequest.create(servlet, List.of());
    }

    private static HttpStatus statusOf(Runnable call) {
        try {
            call.run();
            return null;
        } catch (ResponseStatusException e) {
            return HttpStatus.valueOf(e.getStatusCode().value());
        }
    }

    @Test
    void validTokenAddsIdentityHeaders() {
        ServerRequest out = filters.authenticate(request("Bearer " + token("ROLE_EMPLOYER", 60_000, KEY), null));

        assertThat(out.headers().firstHeader(AuthFilters.USER_ID)).isEqualTo("42");
        assertThat(out.headers().firstHeader(AuthFilters.USER_EMAIL)).isEqualTo("aryan@example.com");
        assertThat(out.headers().firstHeader(AuthFilters.USER_ROLE)).isEqualTo("ROLE_EMPLOYER");
    }

    @Test
    void spoofedHeaderIsStrippedAndReplacedByTokenIdentity() {
        ServerRequest in = request("Bearer " + token("ROLE_JOB_SEEKER", 60_000, KEY), "1");

        ServerRequest stripped = filters.stripIdentityHeaders(in);
        assertThat(stripped.headers().header(AuthFilters.USER_ID)).isEmpty();

        ServerRequest out = filters.authenticate(stripped);
        assertThat(out.headers().header(AuthFilters.USER_ID)).containsExactly("42");
    }

    @Test
    void missingOrMalformedHeaderIs401() {
        assertThat(statusOf(() -> filters.authenticate(request(null, null)))).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(statusOf(() -> filters.authenticate(request("Basic abc", null)))).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(statusOf(() -> filters.authenticate(request("Bearer not.a.jwt", null)))).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void expiredTokenIs401() {
        String expired = token("ROLE_JOB_SEEKER", -1_000, KEY);
        assertThat(statusOf(() -> filters.authenticate(request("Bearer " + expired, null)))).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void tokenSignedWithAnotherKeyIs401() {
        SecretKey attackerKey = Keys.hmacShaKeyFor("attacker-secret-also-longer-than-32-bytes!!".getBytes(StandardCharsets.UTF_8));
        String forged = token("ROLE_ADMIN", 60_000, attackerKey);
        assertThat(statusOf(() -> filters.authenticate(request("Bearer " + forged, null)))).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void requireAdminAllowsOnlyAdmins() {
        ServerRequest admin = filters.authenticate(request("Bearer " + token("ROLE_ADMIN", 60_000, KEY), null));
        ServerRequest employer = filters.authenticate(request("Bearer " + token("ROLE_EMPLOYER", 60_000, KEY), null));

        assertThat(filters.requireAdmin(admin)).isSameAs(admin);
        assertThat(statusOf(() -> filters.requireAdmin(employer))).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void shortSecretFailsAtStartup() {
        assertThatThrownBy(() -> new JwtService("too-short"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void suspendedOrDeletedAccountIsRejectedEvenWithAValidToken() {
        String bearer = "Bearer " + token("ROLE_EMPLOYER", 60_000, KEY);

        statuses.put(42L, "SUSPENDED");
        assertThat(statusOf(() -> filters.authenticate(request(bearer, null)))).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void unknownUserIsRejected() {
        statuses.clear();
        assertThat(statusOf(() -> filters.authenticate(request("Bearer " + token("ROLE_EMPLOYER", 60_000, KEY), null))))
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void userServiceOutageDoesNotLockEveryoneOut() {
        userServiceDown = true;
        ServerRequest out = filters.authenticate(request("Bearer " + token("ROLE_EMPLOYER", 60_000, KEY), null));
        assertThat(out.headers().firstHeader(AuthFilters.USER_ID)).isEqualTo("42");
    }
}
