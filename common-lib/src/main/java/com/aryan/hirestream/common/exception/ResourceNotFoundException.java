package com.aryan.hirestream.common.exception;

import org.springframework.http.HttpStatus;

/** 404: the requested entity does not exist (e.g. job id not found). */
public class ResourceNotFoundException extends HireStreamException {

    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
