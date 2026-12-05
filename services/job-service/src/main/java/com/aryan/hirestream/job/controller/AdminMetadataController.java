package com.aryan.hirestream.job.controller;

import com.aryan.hirestream.common.dto.ApiResponse;
import com.aryan.hirestream.common.dto.JobCategoryResponse;
import com.aryan.hirestream.common.dto.JobSkillResponse;
import com.aryan.hirestream.common.dto.JobTagResponse;
import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.security.RoleGuard;
import com.aryan.hirestream.job.dto.MetadataRequests.CategoryRequest;
import com.aryan.hirestream.job.dto.MetadataRequests.SkillRequest;
import com.aryan.hirestream.job.dto.MetadataRequests.TagRequest;
import com.aryan.hirestream.job.service.MetadataService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Admin-only metadata management (gateway requires ROLE_ADMIN; re-checked here).
 * (Reference: create/update/delete were open to any logged-in user.)
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminMetadataController {

    private static final String ROLE = "X-User-Role";

    private final MetadataService metadataService;

    // categories
    @GetMapping("/job-categories")
    public ApiResponse<List<JobCategoryResponse>> categories(@RequestHeader(ROLE) String role) {
        RoleGuard.require(role, UserRole.ROLE_ADMIN);
        return ApiResponse.ok(metadataService.categories(true));
    }

    @PostMapping("/job-categories")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<JobCategoryResponse> createCategory(@RequestHeader(ROLE) String role, @Valid @RequestBody CategoryRequest req) {
        RoleGuard.require(role, UserRole.ROLE_ADMIN);
        return ApiResponse.ok("Category created", metadataService.createCategory(req));
    }

    @PutMapping("/job-categories/{id}")
    public ApiResponse<JobCategoryResponse> updateCategory(@RequestHeader(ROLE) String role, @PathVariable Long id,
                                                           @Valid @RequestBody CategoryRequest req) {
        RoleGuard.require(role, UserRole.ROLE_ADMIN);
        return ApiResponse.ok("Category updated", metadataService.updateCategory(id, req));
    }

    @DeleteMapping("/job-categories/{id}")
    public ApiResponse<Void> deleteCategory(@RequestHeader(ROLE) String role, @PathVariable Long id) {
        RoleGuard.require(role, UserRole.ROLE_ADMIN);
        metadataService.deleteCategory(id);
        return ApiResponse.message("Category deleted");
    }

    // skills
    @GetMapping("/job-skills")
    public ApiResponse<List<JobSkillResponse>> skills(@RequestHeader(ROLE) String role) {
        RoleGuard.require(role, UserRole.ROLE_ADMIN);
        return ApiResponse.ok(metadataService.skills(null, true));
    }

    @PostMapping("/job-skills")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<JobSkillResponse> createSkill(@RequestHeader(ROLE) String role, @Valid @RequestBody SkillRequest req) {
        RoleGuard.require(role, UserRole.ROLE_ADMIN);
        return ApiResponse.ok("Skill created", metadataService.createSkill(req));
    }

    @PutMapping("/job-skills/{id}")
    public ApiResponse<JobSkillResponse> updateSkill(@RequestHeader(ROLE) String role, @PathVariable Long id,
                                                     @Valid @RequestBody SkillRequest req) {
        RoleGuard.require(role, UserRole.ROLE_ADMIN);
        return ApiResponse.ok("Skill updated", metadataService.updateSkill(id, req));
    }

    @DeleteMapping("/job-skills/{id}")
    public ApiResponse<Void> deleteSkill(@RequestHeader(ROLE) String role, @PathVariable Long id) {
        RoleGuard.require(role, UserRole.ROLE_ADMIN);
        metadataService.deleteSkill(id);
        return ApiResponse.message("Skill deleted");
    }

    // tags
    @PostMapping("/job-tags")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<JobTagResponse> createTag(@RequestHeader(ROLE) String role, @Valid @RequestBody TagRequest req) {
        RoleGuard.require(role, UserRole.ROLE_ADMIN);
        return ApiResponse.ok("Tag created", metadataService.createTag(req));
    }

    @PutMapping("/job-tags/{id}")
    public ApiResponse<JobTagResponse> updateTag(@RequestHeader(ROLE) String role, @PathVariable Long id,
                                                 @Valid @RequestBody TagRequest req) {
        RoleGuard.require(role, UserRole.ROLE_ADMIN);
        return ApiResponse.ok("Tag updated", metadataService.updateTag(id, req));
    }

    @DeleteMapping("/job-tags/{id}")
    public ApiResponse<Void> deleteTag(@RequestHeader(ROLE) String role, @PathVariable Long id) {
        RoleGuard.require(role, UserRole.ROLE_ADMIN);
        metadataService.deleteTag(id);
        return ApiResponse.message("Tag deleted");
    }
}
