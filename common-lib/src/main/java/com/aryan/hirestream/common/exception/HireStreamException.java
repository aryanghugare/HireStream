package com.aryan.hirestream.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Base class for all expected (business) errors. Each subclass maps to one HTTP status,
 * so services just throw and the GlobalExceptionHandler builds the response.
 */
public abstract class HireStreamException extends RuntimeException {

    private final HttpStatus status;

    protected HireStreamException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
