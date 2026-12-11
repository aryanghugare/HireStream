package com.aryan.hirestream.common.dto;

import com.aryan.hirestream.common.enums.CompanyStatus;
import com.aryan.hirestream.common.enums.ExperienceLevel;
import com.aryan.hirestream.common.enums.JobStatus;
import com.aryan.hirestream.common.enums.JobType;
import com.aryan.hirestream.common.enums.WorkMode;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Job as returned to clients and to other services (application-service, ai-service).
 * companyName / companyLogoUrl / companyStatus come from company-service and may be null if it was unreachable.
 */
public record JobResponse(
        Long id,
        String title,
        String description,
        String requirements,
        String responsibilities,
        String benefits,
        Long companyId,
        String companyName,
        String companyLogoUrl,
        CompanyStatus companyStatus,
        Long employerId,
        JobCategoryResponse category,
        List<JobSkillResponse> skills,
        List<JobTagResponse> tags,
        String city,
        String state,
        String country,
        WorkMode workMode,
        JobType jobType,
        ExperienceLevel experienceLevel,
        BigDecimal minSalary,
        BigDecimal maxSalary,
        String currency,
        Integer openings,
        LocalDate applicationDeadline,
        JobStatus status,
        Instant publishedAt,
        Instant closedAt,
        Instant createdAt
) {

    /**
     * False when the company is suspended or waiting for (re)verification: its jobs are then hidden
     * and take no applications. An unknown status (company-service was unreachable) counts as fine.
     */
    public boolean companyAllowed() {
        return companyStatus == null || companyStatus == CompanyStatus.ACTIVE;
    }
}
