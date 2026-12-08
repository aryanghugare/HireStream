package com.aryan.hirestream.common.event;

import com.aryan.hirestream.common.enums.ApplicationStatus;

import java.time.Instant;

/**
 * Published by application-service to Kafka topic {@value #TOPIC} (key = applicationId, value = JSON)
 * whenever an application's status changes. Consumed by notification-service.
 * Carries everything a consumer needs, so consumers never call back into other services.
 *
 * @param eventId unique per event, lets consumers ignore duplicates (Kafka delivers at least once)
 * @param message optional text from the employer
 */
public record ApplicationStatusChangedEvent(
        String eventId,
        Long applicationId,
        Long candidateId,
        String candidateEmail,
        String candidateName,
        Long jobId,
        String jobTitle,
        String companyName,
        ApplicationStatus oldStatus,
        ApplicationStatus newStatus,
        String message,
        Instant changedAt
) {
    public static final String TOPIC = "application.status.changed";
}
