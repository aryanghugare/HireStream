package com.aryan.hirestream.resume.controller;

import com.aryan.hirestream.common.dto.ApiResponse;
import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.security.RoleGuard;
import com.aryan.hirestream.resume.dto.SectionRequests.LanguageRequest;
import com.aryan.hirestream.resume.dto.SectionRequests.ProjectRequest;
import com.aryan.hirestream.resume.dto.SectionRequests.SkillRequest;
import com.aryan.hirestream.resume.service.ProjectSkillLanguageService;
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
public class ProjectSkillLanguageController {

    private final ProjectSkillLanguageService service;

    @GetMapping("/projects")
    public ApiResponse<List<ResumeResponse.Project>> listProjects(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                                  @PathVariable Long resumeId) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok(service.listProjects(userId, resumeId));
    }

    @PostMapping("/projects")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ResumeResponse.Project> addProject(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                          @PathVariable Long resumeId, @Valid @RequestBody ProjectRequest req) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok("Project added", service.addProject(userId, resumeId, req));
    }

    @PutMapping("/projects/{id}")
    public ApiResponse<ResumeResponse.Project> updateProject(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                             @PathVariable Long resumeId, @PathVariable Long id,
                                                             @Valid @RequestBody ProjectRequest req) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok("Project updated", service.updateProject(userId, resumeId, id, req));
    }

    @DeleteMapping("/projects/{id}")
    public ApiResponse<Void> deleteProject(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                           @PathVariable Long resumeId, @PathVariable Long id) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        service.deleteProject(userId, resumeId, id);
        return ApiResponse.message("Project deleted");
    }

    @GetMapping("/skills")
    public ApiResponse<List<ResumeResponse.Skill>> listSkills(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                              @PathVariable Long resumeId) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok(service.listSkills(userId, resumeId));
    }

    @PostMapping("/skills")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ResumeResponse.Skill> addSkill(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                      @PathVariable Long resumeId, @Valid @RequestBody SkillRequest req) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok("Skill added", service.addSkill(userId, resumeId, req));
    }

    @PutMapping("/skills/{id}")
    public ApiResponse<ResumeResponse.Skill> updateSkill(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                         @PathVariable Long resumeId, @PathVariable Long id,
                                                         @Valid @RequestBody SkillRequest req) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok("Skill updated", service.updateSkill(userId, resumeId, id, req));
    }

    @DeleteMapping("/skills/{id}")
    public ApiResponse<Void> deleteSkill(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                         @PathVariable Long resumeId, @PathVariable Long id) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        service.deleteSkill(userId, resumeId, id);
        return ApiResponse.message("Skill deleted");
    }

    @GetMapping("/languages")
    public ApiResponse<List<ResumeResponse.Language>> listLanguages(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                                    @PathVariable Long resumeId) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok(service.listLanguages(userId, resumeId));
    }

    @PostMapping("/languages")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ResumeResponse.Language> addLanguage(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                            @PathVariable Long resumeId, @Valid @RequestBody LanguageRequest req) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok("Language added", service.addLanguage(userId, resumeId, req));
    }

    @PutMapping("/languages/{id}")
    public ApiResponse<ResumeResponse.Language> updateLanguage(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                                               @PathVariable Long resumeId, @PathVariable Long id,
                                                               @Valid @RequestBody LanguageRequest req) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        return ApiResponse.ok("Language updated", service.updateLanguage(userId, resumeId, id, req));
    }

    @DeleteMapping("/languages/{id}")
    public ApiResponse<Void> deleteLanguage(@RequestHeader(UID) Long userId, @RequestHeader(ROLE) String role,
                                            @PathVariable Long resumeId, @PathVariable Long id) {
        RoleGuard.require(role, UserRole.ROLE_JOB_SEEKER);
        service.deleteLanguage(userId, resumeId, id);
        return ApiResponse.message("Language deleted");
    }
}
