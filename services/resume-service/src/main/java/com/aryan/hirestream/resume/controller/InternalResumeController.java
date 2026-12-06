package com.aryan.hirestream.resume.controller;

import com.aryan.hirestream.common.dto.ApiResponse;
import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.resume.service.ResumeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * Service-to-service lookups (application-service, ai-service via Feign).
 * /internal/** is never routed by the gateway, so clients cannot reach it.
 */
@RestController
@RequestMapping("/internal/resumes")
@RequiredArgsConstructor
public class InternalResumeController {

    private final ResumeService resumeService;

    /** ?candidateId= makes it also check ownership (404 if the resume is someone else's). */
    @GetMapping("/{resumeId}")
    public ApiResponse<ResumeResponse> get(@PathVariable Long resumeId,
                                           @RequestParam(required = false) Long candidateId) {
        return ApiResponse.ok(resumeService.internalGet(resumeId, candidateId));
    }

    @GetMapping("/default")
    public ApiResponse<ResumeResponse> defaultOf(@RequestParam Long candidateId) {
        return ApiResponse.ok(resumeService.internalDefault(candidateId));
    }
}
