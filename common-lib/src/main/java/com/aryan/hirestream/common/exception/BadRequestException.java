package com.aryan.hirestream.common.exception;

import org.springframework.http.HttpStatus;

/** 400: the request is invalid for business reasons. */
public class BadRequestException extends HireStreamException {

    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
