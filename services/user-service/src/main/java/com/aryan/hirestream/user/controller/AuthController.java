package com.aryan.hirestream.user.controller;

import com.aryan.hirestream.common.dto.ApiResponse;
import com.aryan.hirestream.user.dto.AuthResponse;
import com.aryan.hirestream.user.dto.LoginRequest;
import com.aryan.hirestream.user.dto.SignupRequest;
import com.aryan.hirestream.user.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Public endpoints (gateway route /auth/** needs no token). */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AuthResponse> signup(@Valid @RequestBody SignupRequest req) {
        return ApiResponse.ok("Registered successfully", authService.signup(req));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest req) {
        return ApiResponse.ok("Logged in successfully", authService.login(req));
    }
}
