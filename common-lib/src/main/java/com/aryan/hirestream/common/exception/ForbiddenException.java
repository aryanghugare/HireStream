package com.aryan.hirestream.common.exception;

import org.springframework.http.HttpStatus;

/** 403: logged in, but not allowed to do this (e.g. editing another employer's job). */
public class ForbiddenException extends HireStreamException {

    public ForbiddenException(String message) {
        super(HttpStatus.FORBIDDEN, message);
    }
}
