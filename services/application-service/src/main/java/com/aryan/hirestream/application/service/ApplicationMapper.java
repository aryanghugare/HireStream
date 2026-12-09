package com.aryan.hirestream.application.service;

import com.aryan.hirestream.application.dto.ApplicationResponse;
import com.aryan.hirestream.application.entity.Application;

final class ApplicationMapper {

    private ApplicationMapper() {
    }

    /** Candidate's view (no employer-only fields). */
    static ApplicationResponse toResponse(Application a) {
        return toResponse(a, false);
    }

    static ApplicationResponse toEmployerResponse(Application a) {
        return toResponse(a, true);
    }

    private static ApplicationResponse toResponse(Application a, boolean employer) {
        return new ApplicationResponse(a.getId(), a.getJobId(), a.getJobTitle(), a.getCompanyId(), a.getCompanyName(),
                a.getCandidateId(), a.getCandidateName(), a.getCandidateEmail(), a.getResumeId(), a.getCoverLetter(),
                a.getExpectedSalary(), a.getAvailableFrom(), a.getStatus(), a.getStatusChangedAt(),
                a.getStatusMessage(), employer ? a.isStarred() : null,
                employer ? a.getAiScore() : null, employer ? a.getAiShortlistStatus() : null,
                a.getWithdrawnReason(), a.getWithdrawnAt(), a.getAppliedAt(), a.getUpdatedAt());
    }
}
