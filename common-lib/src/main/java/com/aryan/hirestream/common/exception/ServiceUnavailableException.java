package com.aryan.hirestream.common.exception;

import org.springframework.http.HttpStatus;

/** 503: a service we depend on (via Feign) is down or not responding. */
public class ServiceUnavailableException extends HireStreamException {

    public ServiceUnavailableException(String message) {
        super(HttpStatus.SERVICE_UNAVAILABLE, message);
    }
}
