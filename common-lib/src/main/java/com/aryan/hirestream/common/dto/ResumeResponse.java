package com.aryan.hirestream.common.dto;

import com.aryan.hirestream.common.enums.JobType;
import com.aryan.hirestream.common.enums.LanguageProficiency;
import com.aryan.hirestream.common.enums.ProficiencyLevel;
import com.aryan.hirestream.common.enums.ResumeTemplate;
import com.aryan.hirestream.common.enums.ResumeVisibility;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * A full resume. In common-lib because application-service (screening) and ai-service read it via Feign.
 */
public record ResumeResponse(
        Long id,
        Long candidateId,
        String title,
        String summary,
        ResumeTemplate template,
        ResumeVisibility visibility,
        /** Only filled in for the owner; null in every other view. */
        String shareToken,
        boolean isDefault,
        PersonalInfo personalInfo,
        List<WorkExperience> workExperiences,
        List<Education> educations,
        List<Project> projects,
        List<Skill> skills,
        List<Language> languages,
        Instant createdAt,
        Instant updatedAt
) {
    public record PersonalInfo(String firstName, String lastName, String headline, String email, String phone,
                               String city, String country, String linkedinUrl, String githubUrl, String portfolioUrl) {
    }

    public record WorkExperience(Long id, String companyName, String jobTitle, JobType employmentType, String location,
                                 LocalDate startDate, LocalDate endDate, boolean currentJob, String description,
                                 List<String> technologies, int displayOrder) {
    }

    public record Education(Long id, String institutionName, String degree, String fieldOfStudy, String grade,
                            LocalDate startDate, LocalDate endDate, boolean current, String description, int displayOrder) {
    }

    public record Project(Long id, String title, String description, String projectUrl, String sourceCodeUrl,
                          LocalDate startDate, LocalDate endDate, List<String> technologies, int displayOrder) {
    }

    public record Skill(Long id, String name, ProficiencyLevel proficiency, Integer yearsOfExperience) {
    }

    public record Language(Long id, String name, LanguageProficiency proficiency) {
    }
}
