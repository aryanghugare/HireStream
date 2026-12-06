package com.aryan.hirestream.resume.dto;

import com.aryan.hirestream.common.enums.JobType;
import com.aryan.hirestream.common.enums.LanguageProficiency;
import com.aryan.hirestream.common.enums.ProficiencyLevel;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Request bodies for the resume sections. Flags are Boolean (missing = false): Jackson 3 rejects
 * a missing value for a primitive boolean.
 */
public final class SectionRequests {

    private SectionRequests() {
    }

    public record WorkExperienceRequest(
            @NotBlank(message = "companyName is required") @Size(max = 150) String companyName,
            @NotBlank(message = "jobTitle is required") @Size(max = 150) String jobTitle,
            JobType employmentType,
            @Size(max = 150) String location,
            @NotNull(message = "startDate is required") @PastOrPresent(message = "startDate cannot be in the future") LocalDate startDate,
            LocalDate endDate,
            Boolean currentJob,
            @Size(max = 5000) String description,
            @Size(max = 20, message = "at most 20 technologies") List<@NotBlank @Size(max = 60) String> technologies,
            @Min(0) Integer displayOrder
    ) {
    }

    public record EducationRequest(
            @NotBlank(message = "institutionName is required") @Size(max = 200) String institutionName,
            @NotBlank(message = "degree is required") @Size(max = 120) String degree,
            @Size(max = 120) String fieldOfStudy,
            @Size(max = 40) String grade,
            @NotNull(message = "startDate is required") LocalDate startDate,
            LocalDate endDate,
            Boolean current,
            @Size(max = 3000) String description,
            @Min(0) Integer displayOrder
    ) {
    }

    public record ProjectRequest(
            @NotBlank(message = "title is required") @Size(max = 150) String title,
            @Size(max = 5000) String description,
            @Pattern(regexp = "^https?://.*", message = "projectUrl must be an http(s) URL") @Size(max = 300) String projectUrl,
            @Pattern(regexp = "^https?://.*", message = "sourceCodeUrl must be an http(s) URL") @Size(max = 300) String sourceCodeUrl,
            LocalDate startDate,
            LocalDate endDate,
            @Size(max = 20, message = "at most 20 technologies") List<@NotBlank @Size(max = 60) String> technologies,
            @Min(0) Integer displayOrder
    ) {
    }

    public record SkillRequest(
            @NotBlank(message = "name is required") @Size(max = 60) String name,
            ProficiencyLevel proficiency,
            @Min(0) @Max(value = 50, message = "yearsOfExperience must be at most 50") Integer yearsOfExperience
    ) {
    }

    public record LanguageRequest(
            @NotBlank(message = "name is required") @Size(max = 60) String name,
            @NotNull(message = "proficiency is required") LanguageProficiency proficiency
    ) {
    }
}
