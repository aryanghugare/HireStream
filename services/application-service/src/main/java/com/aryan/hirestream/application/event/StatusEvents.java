package com.aryan.hirestream.application.event;

import com.aryan.hirestream.application.entity.Application;
import com.aryan.hirestream.common.enums.ApplicationStatus;
import com.aryan.hirestream.common.event.ApplicationStatusChangedEvent;

import java.util.UUID;

/** Builds the Kafka event from the application's stored snapshot (no remote calls). */
public final class StatusEvents {

    private StatusEvents() {
    }

    public static ApplicationStatusChangedEvent of(Application a, ApplicationStatus oldStatus, String message) {
        return new ApplicationStatusChangedEvent(UUID.randomUUID().toString(), a.getId(), a.getCandidateId(),
                a.getCandidateEmail(), a.getCandidateName(), a.getJobId(), a.getJobTitle(), a.getCompanyName(),
                oldStatus, a.getStatus(), message, a.getStatusChangedAt());
    }
}
