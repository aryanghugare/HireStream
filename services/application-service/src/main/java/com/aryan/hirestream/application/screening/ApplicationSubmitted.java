package com.aryan.hirestream.application.screening;

/** Published inside the apply transaction; screening starts only after it commits. */
public record ApplicationSubmitted(Long applicationId) {
}
