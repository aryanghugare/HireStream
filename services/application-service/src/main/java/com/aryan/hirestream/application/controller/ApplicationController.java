package com.aryan.hirestream.application.controller;

import com.aryan.hirestream.application.dto.ApplicationRequests.ApplyRequest;
import com.aryan.hirestream.application.dto.ApplicationRequests.WithdrawRequest;
import com.aryan.hirestream.application.dto.ApplicationResponse;
import com.aryan.hirestream.application.service.ApplicationService;
import com.aryan.hirestream.common.dto.ApiResponse;
import com.aryan.hirestream.common.dto.PageResponse;
import com.aryan.hirestream.common.enums.ApplicationStatus;
import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.security.RoleGuard;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Candidate endpoints. Identity comes from the gateway's X-User-* headers. */
@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class ApplicationController {

    static final String UID = "X-User-Id";
    static final String EMAIL = "X-User-Email";
    static final String ROLE = "X-User-Role";

    private final ApplicationService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ApplicationResponse> apply(@RequestHeader(UID) Long userId, @RequestHeader(EMAIL) String email,
                                                  @RequestHeader(ROLE) String role, @Valid @RequestBody ApplyRequest req) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok("Application submitted", service.apply(userId, email, req));
    }

    @GetMapping("/my")
    public ApiResponse<PageResponse<ApplicationResponse>> mine(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                               @RequestParam(required = false) ApplicationStatus status,
                                                               @RequestParam(defaultValue = "0") int page,
                                                               @RequestParam(defaultValue = "20") int size) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok(service.mine(userId, status, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<ApplicationResponse> get(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                @PathVariable Long id) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok(service.getAsCandidate(userId, id));
    }

    @PatchMapping("/{id}/withdraw")
    public ApiResponse<ApplicationResponse> withdraw(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                     @PathVariable Long id, @Valid @RequestBody(required = false) WithdrawRequest req) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok("Application withdrawn", service.withdraw(userId, id, req));
    }
}
