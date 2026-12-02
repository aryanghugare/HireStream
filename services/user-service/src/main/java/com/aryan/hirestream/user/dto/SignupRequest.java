package com.aryan.hirestream.user.dto;

import com.aryan.hirestream.common.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank(message = "fullName is required")
        @Size(max = 100, message = "fullName must be at most 100 characters")
        String fullName,

        @NotBlank(message = "email is required")
        @Email(message = "email must be valid")
        String email,

        // BCrypt only uses the first 72 bytes, so longer passwords would be silently truncated
        @NotBlank(message = "password is required")
        @Size(min = 8, max = 72, message = "password must be 8-72 characters")
        String password,

        @Size(max = 20, message = "phone must be at most 20 characters")
        String phone,

        @NotNull(message = "role is required (ROLE_JOB_SEEKER or ROLE_EMPLOYER)")
        UserRole role
) {
}
