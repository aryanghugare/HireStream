package com.aryan.hirestream.application.dto;

import com.aryan.hirestream.common.enums.ApplicationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class ReviewRequests {

    private ReviewRequests() {
    }

    /** message (optional) is shown to the candidate and goes into the notification email. */
    public record StatusChangeRequest(
            @NotNull(message = "status is required") ApplicationStatus status,
            @Size(max = 1000, message = "message must be at most 1000 characters") String message
    ) {
    }

    public record NoteRequest(
            @NotBlank(message = "content is required") @Size(max = 3000) String content
    ) {
    }

    public record NoteResponse(Long id, Long authorId, String content, Instant createdAt) {
    }
}
