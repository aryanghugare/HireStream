package com.aryan.hirestream.application.service;

import com.aryan.hirestream.application.dto.ApplicationResponse;
import com.aryan.hirestream.application.entity.Application;

final class ApplicationMapper {

    private ApplicationMapper() {
    }

    static ApplicationResponse toResponse(Application a) {
        return new ApplicationResponse(a.getId(), a.getJobId(), a.getJobTitle(), a.getCompanyId(), a.getCompanyName(),
                a.getCandidateId(), a.getCandidateName(), a.getCandidateEmail(), a.getResumeId(), a.getCoverLetter(),
                a.getExpectedSalary(), a.getAvailableFrom(), a.getStatus(), a.getStatusChangedAt(),
                a.getWithdrawnReason(), a.getWithdrawnAt(), a.getAppliedAt(), a.getUpdatedAt());
    }
}
