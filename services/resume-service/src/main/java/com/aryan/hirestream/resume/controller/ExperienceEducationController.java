package com.aryan.hirestream.resume.controller;

import com.aryan.hirestream.common.dto.ApiResponse;
import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.security.RoleGuard;
import com.aryan.hirestream.resume.dto.SectionRequests.EducationRequest;
import com.aryan.hirestream.resume.dto.SectionRequests.WorkExperienceRequest;
import com.aryan.hirestream.resume.service.ExperienceEducationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.aryan.hirestream.resume.controller.ResumeController.ROLE;
import static com.aryan.hirestream.resume.controller.ResumeController.UID;

@RestController
@RequestMapping("/api/resumes/{resumeId}")
@RequiredArgsConstructor
public class ExperienceEducationController {

    private final ExperienceEducationService service;

    @GetMapping("/work-experiences")
    public ApiResponse<List<ResumeResponse.WorkExperience>> listWork(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                                     @PathVariable Long resumeId) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok(service.listWork(userId, resumeId));
    }

    @PostMapping("/work-experiences")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ResumeResponse.WorkExperience> addWork(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                              @PathVariable Long resumeId, @Valid @RequestBody WorkExperienceRequest req) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok("Work experience added", service.addWork(userId, resumeId, req));
    }

    @PutMapping("/work-experiences/{id}")
    public ApiResponse<ResumeResponse.WorkExperience> updateWork(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                                 @PathVariable Long resumeId, @PathVariable Long id,
                                                                 @Valid @RequestBody WorkExperienceRequest req) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok("Work experience updated", service.updateWork(userId, resumeId, id, req));
    }

    @DeleteMapping("/work-experiences/{id}")
    public ApiResponse<Void> deleteWork(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                        @PathVariable Long resumeId, @PathVariable Long id) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        service.deleteWork(userId, resumeId, id);
        return ApiResponse.message("Work experience deleted");
    }

    @GetMapping("/educations")
    public ApiResponse<List<ResumeResponse.Education>> listEducation(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                                     @PathVariable Long resumeId) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok(service.listEducation(userId, resumeId));
    }

    @PostMapping("/educations")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ResumeResponse.Education> addEducation(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                              @PathVariable Long resumeId, @Valid @RequestBody EducationRequest req) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok("Education added", service.addEducation(userId, resumeId, req));
    }

    @PutMapping("/educations/{id}")
    public ApiResponse<ResumeResponse.Education> updateEducation(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                                 @PathVariable Long resumeId, @PathVariable Long id,
                                                                 @Valid @RequestBody EducationRequest req) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok("Education updated", service.updateEducation(userId, resumeId, id, req));
    }

    @DeleteMapping("/educations/{id}")
    public ApiResponse<Void> deleteEducation(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                             @PathVariable Long resumeId, @PathVariable Long id) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        service.deleteEducation(userId, resumeId, id);
        return ApiResponse.message("Education deleted");
    }
}
