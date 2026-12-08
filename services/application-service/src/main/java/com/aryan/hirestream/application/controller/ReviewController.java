package com.aryan.hirestream.application.controller;

import com.aryan.hirestream.application.dto.ApplicationResponse;
import com.aryan.hirestream.application.dto.ReviewRequests.NoteRequest;
import com.aryan.hirestream.application.dto.ReviewRequests.NoteResponse;
import com.aryan.hirestream.application.dto.ReviewRequests.StatusChangeRequest;
import com.aryan.hirestream.application.service.ReviewService;
import com.aryan.hirestream.common.dto.ApiResponse;
import com.aryan.hirestream.common.dto.PageResponse;
import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.common.enums.ApplicationStatus;
import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.security.RoleGuard;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.aryan.hirestream.application.controller.ApplicationController.ROLE;
import static com.aryan.hirestream.application.controller.ApplicationController.UID;

/** Employer endpoints: only applications to the employer's own jobs are visible. */
@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService service;

    @GetMapping("/received")
    public ApiResponse<PageResponse<ApplicationResponse>> received(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                                   @RequestParam(required = false) Long jobId,
                                                                   @RequestParam(required = false) ApplicationStatus status,
                                                                   @RequestParam(required = false) Boolean starred,
                                                                   @RequestParam(defaultValue = "0") int page,
                                                                   @RequestParam(defaultValue = "20") int size) {
        RoleGuard.require(role, UserRole.ROLE_EMPLOYER);
        return ApiResponse.ok(service.received(userId, jobId, status, starred, page, size));
    }

    @GetMapping("/received/{id}")
    public ApiResponse<ApplicationResponse> get(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                @PathVariable Long id) {
        RoleGuard.require(role, UserRole.ROLE_EMPLOYER);
        return ApiResponse.ok(service.get(userId, id));
    }

    @GetMapping("/received/{id}/resume")
    public ApiResponse<ResumeResponse> resume(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                              @PathVariable Long id) {
        RoleGuard.require(role, UserRole.ROLE_EMPLOYER);
        return ApiResponse.ok(service.resume(userId, id));
    }

    @PatchMapping("/received/{id}/status")
    public ApiResponse<ApplicationResponse> changeStatus(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                         @PathVariable Long id, @Valid @RequestBody StatusChangeRequest req) {
        RoleGuard.require(role, UserRole.ROLE_EMPLOYER);
        return ApiResponse.ok("Status updated", service.changeStatus(userId, id, req));
    }

    @PatchMapping("/received/{id}/star")
    public ApiResponse<ApplicationResponse> star(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                 @PathVariable Long id) {
        RoleGuard.require(role, UserRole.ROLE_EMPLOYER);
        return ApiResponse.ok(service.toggleStar(userId, id));
    }

    @PostMapping("/received/{id}/notes")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<NoteResponse> addNote(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                             @PathVariable Long id, @Valid @RequestBody NoteRequest req) {
        RoleGuard.require(role, UserRole.ROLE_EMPLOYER);
        return ApiResponse.ok("Note added", service.addNote(userId, id, req));
    }

    @GetMapping("/received/{id}/notes")
    public ApiResponse<List<NoteResponse>> notes(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                 @PathVariable Long id) {
        RoleGuard.require(role, UserRole.ROLE_EMPLOYER);
        return ApiResponse.ok(service.notes(userId, id));
    }
}
