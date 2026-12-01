package com.aryan.hirestream.common.enums;

/** Lifecycle of a job application. Changes are published to Kafka. */
public enum ApplicationStatus {
    PENDING,
    REVIEWING,
    SHORTLISTED,
    INTERVIEW_SCHEDULED,
    REJECTED,
    HIRED,
    WITHDRAWN
}
