package com.aryan.hirestream.preference.controller;

import com.aryan.hirestream.common.dto.ApiResponse;
import com.aryan.hirestream.common.dto.PageResponse;
import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.security.RoleGuard;
import com.aryan.hirestream.preference.dto.SavedJobResponse;
import com.aryan.hirestream.preference.service.SavedJobService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * A job seeker's saved jobs, keyed by jobId (the frontend knows the job, not the saved-row id).
 * Identity comes from the gateway's X-User-* headers.
 */
@RestController
@RequestMapping("/api/preferences/saved-jobs")
@RequiredArgsConstructor
public class SavedJobController {

    static final String UID = "X-User-Id";
    static final String ROLE = "X-User-Role";

    private final SavedJobService service;

    @PostMapping("/{jobId}")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<SavedJobResponse> save(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                              @PathVariable Long jobId) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok("Job saved", service.save(userId, jobId));
    }

    @GetMapping
    public ApiResponse<PageResponse<SavedJobResponse>> mine(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                            @RequestParam(defaultValue = "0") int page,
                                                            @RequestParam(defaultValue = "20") int size) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok(service.mine(userId, page, size));
    }

    /** All saved job ids (max 200), so the job list can show which ones are saved. */
    @GetMapping("/ids")
    public ApiResponse<List<Long>> ids(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok(service.savedJobIds(userId));
    }

    @DeleteMapping("/{jobId}")
    public ApiResponse<Void> unsave(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                    @PathVariable Long jobId) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        service.unsave(userId, jobId);
        return ApiResponse.message("Job removed from saved jobs");
    }
}
