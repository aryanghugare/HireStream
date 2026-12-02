package com.aryan.hirestream.user.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Partial update: null fields are left unchanged. */
public record UpdateProfileRequest(
        @Size(min = 1, max = 100, message = "fullName must be 1-100 characters")
        String fullName,

        @Size(max = 20, message = "phone must be at most 20 characters")
        String phone,

        @Size(max = 500, message = "profileImage URL is too long")
        @Pattern(regexp = "^https?://.*", message = "profileImage must be an http(s) URL")
        String profileImage
) {
}
