package com.aryan.hirestream.ai.controller;

import com.aryan.hirestream.ai.matching.JobIndexer;
import com.aryan.hirestream.ai.matching.MatchService;
import com.aryan.hirestream.ai.matching.MatchService.JobMatch;
import com.aryan.hirestream.common.dto.ApiResponse;
import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.security.RoleGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.aryan.hirestream.ai.controller.ResumeAiController.ROLE;
import static com.aryan.hirestream.ai.controller.ResumeAiController.UID;

/** Semantic job matching backed by pgvector. */
@RestController
@RequestMapping("/api/ai/match")
@RequiredArgsConstructor
public class MatchController {

    private final MatchService matchService;
    private final JobIndexer indexer;

    /** Jobs that fit the candidate's resume (default resume unless resumeId is given). */
    @GetMapping("/jobs")
    public ApiResponse<List<JobMatch>> forMe(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                             @RequestParam(required = false) Long resumeId,
                                             @RequestParam(defaultValue = "10") int limit) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok(matchService.forResume(userId, resumeId, limit));
    }

    /** Jobs similar to an open job. Any signed-in user. */
    @GetMapping("/jobs/{jobId}/similar")
    public ApiResponse<List<JobMatch>> similar(@PathVariable Long jobId, @RequestParam(defaultValue = "5") int limit) {
        return ApiResponse.ok(matchService.similarTo(jobId, limit));
    }

    /** Admin: re-index now instead of waiting for the next scheduled run. */
    @PostMapping("/reindex")
    public ApiResponse<JobIndexer.SyncResult> reindex(@RequestHeader(ROLE) String role) {
        RoleGuard.require(role, UserRole.ROLE_ADMIN);
        return ApiResponse.ok("Job index updated", indexer.sync());
    }
}
