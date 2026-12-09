package com.aryan.hirestream.ai.dto;

import com.aryan.hirestream.common.enums.ExperienceLevel;
import com.aryan.hirestream.common.enums.JobType;
import com.aryan.hirestream.common.enums.WorkMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Requests and responses for job writing (employers), cover letters (candidates) and AI search. */
public final class JobAiDtos {

    private JobAiDtos() {
    }

    // ---------------- employer: writing a job post

    public record JobDescriptionRequest(@NotBlank @Size(max = 100) String title,
                                        @Size(max = 20) List<@Size(max = 50) String> skills,
                                        ExperienceLevel experienceLevel,
                                        JobType jobType,
                                        WorkMode workMode,
                                        @Size(max = 100) String category,
                                        @Size(max = 1000) String additionalContext) {
    }

    public record JobSuggestionsRequest(@NotBlank @Size(max = 100) String title,
                                        @Size(max = 100) String category,
                                        @Size(max = 3000) String description) {
    }

    /** Everything for the job form in ONE Gemini call (the reference made a separate call per field). */
    public record JobSuggestions(List<String> requirements, List<String> responsibilities, List<String> benefits,
                                 List<String> skills, List<String> tags) {
    }

    public record SalaryRangeRequest(@NotBlank @Size(max = 100) String title,
                                     @Size(max = 20) List<@Size(max = 50) String> skills,
                                     ExperienceLevel experienceLevel,
                                     JobType jobType,
                                     @Size(max = 100) String location,
                                     @Size(min = 3, max = 3) String currency) {
    }

    /** An AI estimate, not market data: the UI should label it that way. */
    public record SalaryRange(Long minSalary, Long maxSalary, String currency, String period, String marketInsight) {
    }

    // ---------------- candidate: cover letter

    public record CoverLetterRequest(@NotNull Long jobId, @NotNull Long resumeId, @Size(max = 500) String notes) {
    }

    // ---------------- anyone signed in: natural-language search

    public record SearchRequest(@NotBlank @Size(max = 300) String query) {
    }

    /**
     * Filters for GET /api/jobs. Enum values are checked against ours (unknown values dropped).
     * searchParams = the same filters as query parameters, ready for the job search call.
     */
    public record SearchCriteria(String keyword, String city, String country, WorkMode workMode, JobType jobType,
                                 ExperienceLevel experienceLevel, BigDecimal minSalary, List<String> skills,
                                 Map<String, String> searchParams) {
    }
}
