package com.aryan.hirestream.ai.controller;

import com.aryan.hirestream.ai.dto.AiText;
import com.aryan.hirestream.ai.dto.JobAiDtos.*;
import com.aryan.hirestream.ai.service.JobAiService;
import com.aryan.hirestream.ai.service.SearchAiService;
import com.aryan.hirestream.common.dto.ApiResponse;
import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.security.RoleGuard;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import static com.aryan.hirestream.ai.controller.ResumeAiController.ROLE;
import static com.aryan.hirestream.ai.controller.ResumeAiController.UID;

/** Job writing for employers, cover letters for candidates, AI search for anyone signed in. */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class JobAiController {

    private final JobAiService jobAi;
    private final SearchAiService searchAi;

    @PostMapping("/jobs/description")
    public ApiResponse<AiText> description(@RequestHeader(ROLE) String role, @Valid @RequestBody JobDescriptionRequest req) {
        RoleGuard.require(role, UserRole.ROLE_EMPLOYER);
        return ApiResponse.ok(jobAi.description(req));
    }

    @PostMapping("/jobs/suggestions")
    public ApiResponse<JobSuggestions> suggestions(@RequestHeader(ROLE) String role, @Valid @RequestBody JobSuggestionsRequest req) {
        RoleGuard.require(role, UserRole.ROLE_EMPLOYER);
        return ApiResponse.ok(jobAi.suggestions(req));
    }

    @PostMapping("/jobs/salary-range")
    public ApiResponse<SalaryRange> salaryRange(@RequestHeader(ROLE) String role, @Valid @RequestBody SalaryRangeRequest req) {
        RoleGuard.require(role, UserRole.ROLE_EMPLOYER);
        return ApiResponse.ok(jobAi.salaryRange(req));
    }

    @PostMapping("/applications/cover-letter")
    public ApiResponse<AiText> coverLetter(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                           @Valid @RequestBody CoverLetterRequest req) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok(jobAi.coverLetter(userId, req));
    }

    @PostMapping("/search")
    public ApiResponse<SearchCriteria> search(@Valid @RequestBody SearchRequest req) {
        return ApiResponse.ok(searchAi.parse(req.query()));
    }
}
