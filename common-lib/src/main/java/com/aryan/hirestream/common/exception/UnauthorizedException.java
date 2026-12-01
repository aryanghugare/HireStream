package com.aryan.hirestream.common.exception;

import org.springframework.http.HttpStatus;

/** 401: not logged in or bad credentials. */
public class UnauthorizedException extends HireStreamException {

    public UnauthorizedException(String message) {
        super(HttpStatus.UNAUTHORIZED, message);
    }
}
