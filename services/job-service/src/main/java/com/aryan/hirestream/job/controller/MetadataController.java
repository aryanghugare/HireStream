package com.aryan.hirestream.job.controller;

import com.aryan.hirestream.common.dto.ApiResponse;
import com.aryan.hirestream.common.dto.JobCategoryResponse;
import com.aryan.hirestream.common.dto.JobSkillResponse;
import com.aryan.hirestream.common.dto.JobTagResponse;
import com.aryan.hirestream.common.enums.SkillCategory;
import com.aryan.hirestream.job.mapper.MetadataMapper;
import com.aryan.hirestream.job.service.MetadataService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Read-only metadata for any logged-in user (dropdowns, filters). Only active items. */
@RestController
@RequiredArgsConstructor
public class MetadataController {

    private final MetadataService metadataService;

    @GetMapping("/api/job-categories")
    public ApiResponse<List<JobCategoryResponse>> categories() {
        return ApiResponse.ok(metadataService.categories(false));
    }

    @GetMapping("/api/job-categories/{id}")
    public ApiResponse<JobCategoryResponse> category(@PathVariable Long id) {
        return ApiResponse.ok(MetadataMapper.toResponse(metadataService.category(id)));
    }

    @GetMapping("/api/job-skills")
    public ApiResponse<List<JobSkillResponse>> skills(@RequestParam(required = false) SkillCategory category) {
        return ApiResponse.ok(metadataService.skills(category, false));
    }

    @GetMapping("/api/job-tags")
    public ApiResponse<List<JobTagResponse>> tags() {
        return ApiResponse.ok(metadataService.tags());
    }
}
