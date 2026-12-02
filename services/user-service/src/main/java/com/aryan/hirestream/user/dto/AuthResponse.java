package com.aryan.hirestream.user.dto;

import com.aryan.hirestream.common.dto.UserResponse;

/** Returned by signup and login. The frontend sends token back as "Authorization: Bearer <token>". */
public record AuthResponse(
        String token,
        String tokenType,
        long expiresInSeconds,
        UserResponse user
) {
}
