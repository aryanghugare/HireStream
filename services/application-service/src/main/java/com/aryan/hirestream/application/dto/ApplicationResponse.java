package com.aryan.hirestream.application.dto;

import com.aryan.hirestream.common.enums.ApplicationStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record ApplicationResponse(
        Long id,
        Long jobId,
        String jobTitle,
        Long companyId,
        String companyName,
        Long candidateId,
        String candidateName,
        String candidateEmail,
        Long resumeId,
        String coverLetter,
        BigDecimal expectedSalary,
        LocalDate availableFrom,
        ApplicationStatus status,
        Instant statusChangedAt,
        String statusMessage,
        /** Employer-only; null in the candidate's view. */
        Boolean starred,
        String withdrawnReason,
        Instant withdrawnAt,
        Instant appliedAt,
        Instant updatedAt
) {
}
