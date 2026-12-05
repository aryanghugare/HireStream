package com.aryan.hirestream.job.controller;

import com.aryan.hirestream.common.dto.ApiResponse;
import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.common.dto.PageResponse;
import com.aryan.hirestream.common.enums.JobStatus;
import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.security.RoleGuard;
import com.aryan.hirestream.job.service.JobService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** Admin view of all jobs in any status (gateway requires ROLE_ADMIN; re-checked here). */
@RestController
@RequestMapping("/api/admin/jobs")
@RequiredArgsConstructor
public class AdminJobController {

    private final JobService jobService;

    @GetMapping
    public ApiResponse<PageResponse<JobResponse>> list(@RequestHeader("X-User-Role") String role,
                                                       @RequestParam(required = false) JobStatus status,
                                                       @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "20") int size) {
        RoleGuard.require(role, UserRole.ROLE_ADMIN);
        return ApiResponse.ok(jobService.adminList(status, page, size));
    }

    @GetMapping("/{jobId}")
    public ApiResponse<JobResponse> get(@RequestHeader("X-User-Role") String role, @PathVariable Long jobId) {
        RoleGuard.require(role, UserRole.ROLE_ADMIN);
        return ApiResponse.ok(jobService.getAny(jobId));
    }
}
