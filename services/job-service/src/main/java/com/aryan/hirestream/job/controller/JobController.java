package com.aryan.hirestream.job.controller;

import com.aryan.hirestream.common.dto.ApiResponse;
import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.common.dto.PageResponse;
import com.aryan.hirestream.common.enums.JobStatus;
import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.security.RoleGuard;
import com.aryan.hirestream.job.dto.JobRequest;
import com.aryan.hirestream.job.dto.JobSearchCriteria;
import com.aryan.hirestream.job.service.JobService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
public class JobController {

    private static final String UID = "X-User-Id";
    private static final String ROLE = "X-User-Role";

    private final JobService jobService;

    // ---------- employer ----------

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<JobResponse> create(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                           @Valid @RequestBody JobRequest req) {
        RoleGuard.require(role, UserRole.ROLE_EMPLOYER);
        return ApiResponse.ok("Job created as draft", jobService.create(userId, req));
    }

    @GetMapping("/my")
    public ApiResponse<PageResponse<JobResponse>> mine(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                       @RequestParam(required = false) JobStatus status,
                                                       @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "20") int size) {
        RoleGuard.require(role, UserRole.ROLE_EMPLOYER);
        return ApiResponse.ok(jobService.mine(userId, status, page, size));
    }

    @PutMapping("/{jobId}")
    public ApiResponse<JobResponse> update(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                           @PathVariable Long jobId, @Valid @RequestBody JobRequest req) {
        RoleGuard.require(role, UserRole.ROLE_EMPLOYER);
        return ApiResponse.ok("Job updated", jobService.update(userId, jobId, req));
    }

    @PatchMapping("/{jobId}/publish")
    public ApiResponse<JobResponse> publish(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                            @PathVariable Long jobId) {
        RoleGuard.require(role, UserRole.ROLE_EMPLOYER);
        return ApiResponse.ok("Job published", jobService.publish(userId, jobId));
    }

    @PatchMapping("/{jobId}/close")
    public ApiResponse<JobResponse> close(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                          @PathVariable Long jobId) {
        RoleGuard.require(role, UserRole.ROLE_EMPLOYER);
        return ApiResponse.ok("Job closed", jobService.close(userId, jobId));
    }

    @DeleteMapping("/{jobId}")
    public ApiResponse<Void> delete(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                    @PathVariable Long jobId) {
        RoleGuard.require(role, UserRole.ROLE_EMPLOYER);
        jobService.delete(userId, jobId);
        return ApiResponse.message("Job deleted");
    }

    // ---------- anyone logged in ----------

    /** Search OPEN jobs. All filters optional; see JobSearchCriteria. */
    @GetMapping
    public ApiResponse<PageResponse<JobResponse>> search(@ModelAttribute JobSearchCriteria criteria,
                                                         @RequestParam(defaultValue = "0") int page,
                                                         @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(jobService.search(criteria, page, size));
    }

    @GetMapping("/{jobId}")
    public ApiResponse<JobResponse> get(@RequestHeader(UID) Long userId, @PathVariable Long jobId) {
        return ApiResponse.ok(jobService.getVisible(jobId, userId));
    }
}
