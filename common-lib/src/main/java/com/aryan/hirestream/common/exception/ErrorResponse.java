package com.aryan.hirestream.common.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

/**
 * Standard JSON body for every error from every service:
 * { "timestamp": "...", "status": 404, "error": "Not Found", "message": "...", "path": "/api/jobs/9" }
 * fieldErrors is only present for validation failures.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors
) {
}
