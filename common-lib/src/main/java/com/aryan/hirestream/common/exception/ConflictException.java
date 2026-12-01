package com.aryan.hirestream.common.exception;

import org.springframework.http.HttpStatus;

/** 409: the request clashes with existing data (e.g. email already registered). */
public class ConflictException extends HireStreamException {

    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
