package com.aryan.hirestream.gateway.error;

import com.aryan.hirestream.gateway.ratelimit.TooManyRequestsException;
import org.springframework.http.HttpHeaders;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Errors raised by the gateway itself (not by downstream services, whose responses
 * are passed through untouched). Same JSON shape as common-lib's ErrorResponse.
 */
@RestControllerAdvice
public class GatewayExceptionHandler {

    /** Load balancer found no instance in Eureka: "503 Unable to find instance for job-service". */
    @ExceptionHandler(HttpStatusCodeException.class)
    public ResponseEntity<Map<String, Object>> handleStatusCode(HttpStatusCodeException ex, HttpServletRequest req) {
        return build(ex.getStatusCode(), ex.getStatusText(), req);
    }

    /** Instance is registered but cannot be reached (crashed, network issue). */
    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<Map<String, Object>> handleUnreachable(ResourceAccessException ex, HttpServletRequest req) {
        return build(HttpStatus.SERVICE_UNAVAILABLE, "Service is unreachable", req);
    }

    /** Thrown by gateway filters, e.g. 401 for a bad JWT. */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleResponseStatus(ResponseStatusException ex, HttpServletRequest req) {
        return build(ex.getStatusCode(), ex.getReason(), req);
    }

    /** Rate limit hit: 429 plus Retry-After so clients know when to try again. */
    @ExceptionHandler(TooManyRequestsException.class)
    public ResponseEntity<Map<String, Object>> handleTooMany(TooManyRequestsException ex, HttpServletRequest req) {
        ResponseEntity<Map<String, Object>> res = build(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage(), req);
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.retryAfterSeconds()))
                .body(res.getBody());
    }

    private ResponseEntity<Map<String, Object>> build(HttpStatusCode status, String message, HttpServletRequest req) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status.value());
        body.put("error", HttpStatus.valueOf(status.value()).getReasonPhrase());
        body.put("message", message);
        body.put("path", req.getRequestURI());
        return ResponseEntity.status(status).body(body);
    }
}
