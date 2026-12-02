package com.aryan.hirestream.user.controller;

import com.aryan.hirestream.common.dto.UserResponse;
import com.aryan.hirestream.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Service-to-service API (called via Feign, e.g. application-service needs a candidate's name/email).
 * The gateway has no route for /internal/**, so browsers cannot reach it.
 * Returns the DTO directly (no ApiResponse wrapper) to keep Feign clients simple.
 */
@RestController
@RequestMapping("/internal/users")
@RequiredArgsConstructor
public class InternalUserController {

    private final UserService userService;

    @GetMapping("/{userId}")
    public UserResponse getById(@PathVariable Long userId) {
        return userService.getById(userId);
    }
}
