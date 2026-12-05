package com.aryan.hirestream.job.dto;

import com.aryan.hirestream.common.enums.ExperienceLevel;
import com.aryan.hirestream.common.enums.JobType;
import com.aryan.hirestream.common.enums.WorkMode;

import java.math.BigDecimal;
import java.util.List;

/**
 * Query parameters for job search, e.g.
 * /api/jobs?keyword=java&skillIds=1,2&workMode=REMOTE&minSalary=800000&sort=SALARY&page=0&size=20
 * Every filter is optional. There is deliberately NO status filter: search only returns OPEN jobs.
 */
public record JobSearchCriteria(
        String keyword,
        Long categoryId,
        List<Long> skillIds,
        Long companyId,
        String city,
        String country,
        WorkMode workMode,
        JobType jobType,
        ExperienceLevel experienceLevel,
        /** Only jobs whose max salary is at least this. */
        BigDecimal minSalary,
        SortBy sort
) {
    public enum SortBy { NEWEST, SALARY }
}
