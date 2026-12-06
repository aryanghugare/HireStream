package com.aryan.hirestream.resume.controller;

import com.aryan.hirestream.common.dto.ApiResponse;
import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.security.RoleGuard;
import com.aryan.hirestream.resume.dto.ResumeRequests.PersonalInfoRequest;
import com.aryan.hirestream.resume.dto.ResumeRequests.ResumeRequest;
import com.aryan.hirestream.resume.dto.ResumeSummary;
import com.aryan.hirestream.resume.service.ResumeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** A job seeker's own resumes. Every call is scoped to X-User-Id (set by the gateway). */
@RestController
@RequestMapping("/api/resumes")
@RequiredArgsConstructor
public class ResumeController {

    static final String UID = "X-User-Id";
    static final String ROLE = "X-User-Role";

    private final ResumeService resumeService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ResumeResponse> create(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                              @Valid @RequestBody ResumeRequest req) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok("Resume created", resumeService.create(userId, req));
    }

    @GetMapping("/my")
    public ApiResponse<List<ResumeSummary>> mine(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok(resumeService.mine(userId));
    }

    @GetMapping("/{resumeId}")
    public ApiResponse<ResumeResponse> get(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                           @PathVariable Long resumeId) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok(resumeService.get(userId, resumeId));
    }

    /** Employers / admins viewing a candidate's PUBLIC resume. */
    @GetMapping("/{resumeId}/public")
    public ApiResponse<ResumeResponse> viewPublic(@RequestHeader(ROLE) String role, @PathVariable Long resumeId) {
        RoleGuard.require(role, UserRole.ROLE_EMPLOYER, UserRole.ROLE_ADMIN);
        return ApiResponse.ok(resumeService.viewPublic(resumeId));
    }

    /** Anyone signed in who has the share link of a LINK_ONLY resume. */
    @GetMapping("/shared/{token}")
    public ApiResponse<ResumeResponse> viewShared(@PathVariable String token) {
        return ApiResponse.ok(resumeService.viewShared(token));
    }

    @PutMapping("/{resumeId}")
    public ApiResponse<ResumeResponse> update(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                              @PathVariable Long resumeId, @Valid @RequestBody ResumeRequest req) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok("Resume updated", resumeService.update(userId, resumeId, req));
    }

    @PutMapping("/{resumeId}/personal-info")
    public ApiResponse<ResumeResponse> personalInfo(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                    @PathVariable Long resumeId, @Valid @RequestBody PersonalInfoRequest req) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok("Personal info updated", resumeService.updatePersonalInfo(userId, resumeId, req));
    }

    @PatchMapping("/{resumeId}/default")
    public ApiResponse<ResumeResponse> makeDefault(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                   @PathVariable Long resumeId) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok("Default resume set", resumeService.makeDefault(userId, resumeId));
    }

    @DeleteMapping("/{resumeId}")
    public ApiResponse<Void> delete(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                    @PathVariable Long resumeId) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        resumeService.delete(userId, resumeId);
        return ApiResponse.message("Resume deleted");
    }
}
