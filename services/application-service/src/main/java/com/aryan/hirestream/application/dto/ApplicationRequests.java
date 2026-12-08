package com.aryan.hirestream.application.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class ApplicationRequests {

    private ApplicationRequests() {
    }

    /** resumeId is optional: the candidate's default resume is used when it is missing. */
    public record ApplyRequest(
            @NotNull(message = "jobId is required") Long jobId,
            Long resumeId,
            @Size(max = 5000, message = "coverLetter must be at most 5000 characters") String coverLetter,
            @PositiveOrZero(message = "expectedSalary cannot be negative") @Digits(integer = 10, fraction = 2) BigDecimal expectedSalary,
            @FutureOrPresent(message = "availableFrom cannot be in the past") LocalDate availableFrom
    ) {
    }

    public record WithdrawRequest(@Size(max = 500) String reason) {
    }
}
