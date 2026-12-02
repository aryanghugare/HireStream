package com.aryan.hirestream.common.dto;

import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.enums.UserStatus;

import java.time.Instant;

/**
 * Public view of a user (never includes the password hash).
 * In common-lib because other services (e.g. application-service) receive it via Feign.
 */
public record UserResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        String profileImage,
        UserRole role,
        UserStatus status,
        Instant lastLoginAt,
        Instant createdAt
) {
}
