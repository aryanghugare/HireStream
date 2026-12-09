package com.aryan.hirestream.ai.controller;

import com.aryan.hirestream.ai.dto.AiText;
import com.aryan.hirestream.ai.dto.ResumeAiDtos.*;
import com.aryan.hirestream.ai.service.ResumeAiService;
import com.aryan.hirestream.common.dto.ApiResponse;
import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.security.RoleGuard;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** Job seeker resume help. Identity comes from the gateway's X-User-* headers. */
@RestController
@RequestMapping("/api/ai/resume")
@RequiredArgsConstructor
public class ResumeAiController {

    static final String UID = "X-User-Id";
    static final String ROLE = "X-User-Role";

    private final ResumeAiService service;

    @PostMapping("/summary")
    public ApiResponse<AiText> summary(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                       @Valid @RequestBody ResumeRequest req) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok(service.summary(userId, req));
    }

    @PostMapping("/experience-bullets")
    public ApiResponse<BulletsResponse> bullets(@RequestHeader(ROLE) String role, @Valid @RequestBody BulletsRequest req) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok(service.bullets(req));
    }

    @PostMapping("/review")
    public ApiResponse<ResumeReview> review(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                            @Valid @RequestBody ResumeRequest req) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok(service.review(userId, req));
    }

    @PostMapping("/career-feedback")
    public ApiResponse<CareerFeedback> careerFeedback(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                      @Valid @RequestBody ResumeRequest req) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok(service.careerFeedback(userId, req));
    }

    @PostMapping("/skills-gap")
    public ApiResponse<SkillsGap> skillsGap(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                            @Valid @RequestBody SkillsGapRequest req) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok(service.skillsGap(userId, req));
    }
}
