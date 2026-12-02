package com.aryan.hirestream.user.controller;

import com.aryan.hirestream.common.dto.ApiResponse;
import com.aryan.hirestream.common.dto.UserResponse;
import com.aryan.hirestream.user.dto.UpdateProfileRequest;
import com.aryan.hirestream.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * The logged-in user's own profile. The gateway verified the JWT and set X-User-Id,
 * so a user can only ever read/change their own record.
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ApiResponse<UserResponse> me(@RequestHeader("X-User-Id") Long userId) {
        return ApiResponse.ok(userService.getProfile(userId));
    }

    @PutMapping("/me")
    public ApiResponse<UserResponse> updateMe(@RequestHeader("X-User-Id") Long userId,
                                              @Valid @RequestBody UpdateProfileRequest req) {
        return ApiResponse.ok("Profile updated", userService.updateProfile(userId, req));
    }
}
