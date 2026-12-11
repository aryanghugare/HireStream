package com.aryan.hirestream.gateway.security;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.function.ServerRequest;

import java.util.Locale;

/**
 * "before" filters used by the routes.
 *
 * Services trust X-User-* headers, so the gateway must be the only one setting them:
 * 1. stripIdentityHeaders: on EVERY route, delete any X-User-* the client sent (anti-spoofing).
 * 2. authenticate: on protected routes, verify the JWT, check the account is still active,
 *    and add the real X-User-* headers.
 * 3. requireAdmin: on admin routes, additionally require ROLE_ADMIN.
 */
@Component
public class AuthFilters {

    public static final String USER_ID = "X-User-Id";
    public static final String USER_EMAIL = "X-User-Email";
    public static final String USER_ROLE = "X-User-Role";
    private static final String BEARER = "Bearer ";

    private final JwtService jwtService;
    private final AccountStatusChecker accounts;

    public AuthFilters(JwtService jwtService, AccountStatusChecker accounts) {
        this.jwtService = jwtService;
        this.accounts = accounts;
    }

    public ServerRequest stripIdentityHeaders(ServerRequest request) {
        return ServerRequest.from(request)
                .headers(h -> {
                    h.remove(USER_ID);
                    h.remove(USER_EMAIL);
                    h.remove(USER_ROLE);
                })
                .build();
    }

    public ServerRequest authenticate(ServerRequest request) {
        String header = request.headers().firstHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing or invalid Authorization header");
        }
        JwtService.AuthenticatedUser user = jwtService.verify(header.substring(BEARER.length()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired token"));

        // The token is genuine, but the account may have been suspended or deleted since it was issued.
        String status = accounts.statusOf(user.userId());
        if (!accounts.isAllowed(status)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    AccountStatusChecker.MISSING.equals(status) ? "Account no longer exists"
                            : "Account is " + status.toLowerCase(Locale.ROOT));
        }

        return ServerRequest.from(request)
                .header(USER_ID, String.valueOf(user.userId()))
                .header(USER_EMAIL, user.email())
                .header(USER_ROLE, user.role())
                .build();
    }

    /** Must run after authenticate(), which sets X-User-Role from the verified token. */
    public ServerRequest requireAdmin(ServerRequest request) {
        if (!"ROLE_ADMIN".equals(request.headers().firstHeader(USER_ROLE))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin access required");
        }
        return request;
    }
}
