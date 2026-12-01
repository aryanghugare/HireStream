package com.aryan.hirestream.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Verifies JWTs issued by the user service (same HS256 secret on both sides).
 * Token claims: sub = userId, email, role (e.g. ROLE_EMPLOYER).
 */
@Component
public class JwtService {

    private final SecretKey key;

    public JwtService(@Value("${hirestream.jwt.secret}") String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            // HS256 needs a key of at least 256 bits; fail at startup, not at first request.
            throw new IllegalStateException("hirestream.jwt.secret (JWT_SECRET) must be at least 32 bytes");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
    }

    /** Returns the user if the token has a valid signature, is not expired and has all claims; otherwise empty. */
    public Optional<AuthenticatedUser> verify(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(token)
                    .getPayload();
            String email = claims.get("email", String.class);
            String role = claims.get("role", String.class);
            if (claims.getSubject() == null || email == null || role == null) {
                return Optional.empty();
            }
            return Optional.of(new AuthenticatedUser(Long.valueOf(claims.getSubject()), email, role));
        } catch (JwtException | IllegalArgumentException e) {
            // bad signature, expired, malformed, or non-numeric subject
            return Optional.empty();
        }
    }

    public record AuthenticatedUser(Long userId, String email, String role) {
    }
}
