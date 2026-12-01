package com.aryan.hirestream.common.dto;

import java.time.Instant;

/**
 * Standard JSON wrapper for successful responses from every service:
 * { "success": true, "message": "...", "data": { ... }, "timestamp": "..." }
 *
 * @param <T> type of the payload
 */
public record ApiResponse<T>(boolean success, String message, T data, Instant timestamp) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, "OK", data, Instant.now());
    }

    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, message, data, Instant.now());
    }

    /** For actions with nothing to return, e.g. delete. */
    public static ApiResponse<Void> message(String message) {
        return new ApiResponse<>(true, message, null, Instant.now());
    }
}
