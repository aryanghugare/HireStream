package com.aryan.hirestream.job.repository;

import com.aryan.hirestream.common.enums.JobStatus;
import com.aryan.hirestream.job.dto.JobSearchCriteria;
import com.aryan.hirestream.job.entity.Job;
import com.aryan.hirestream.job.entity.JobSkill;
import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** Builds the WHERE clause for job search from whichever filters were given. */
public final class JobSpecifications {

    private JobSpecifications() {
    }

    /**
     * Public search: always OPEN, not past the application deadline (today = the date in the business
     * time zone), and not from a company that is suspended or waiting for re-verification.
     */
    public static Specification<Job> publicSearch(JobSearchCriteria c, LocalDate today, Collection<Long> blockedCompanyIds) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();

            p.add(cb.equal(root.get("status"), JobStatus.OPEN));
            p.add(cb.or(cb.isNull(root.get("applicationDeadline")),
                    cb.greaterThanOrEqualTo(root.get("applicationDeadline"), today)));
            if (!blockedCompanyIds.isEmpty()) p.add(cb.not(root.get("companyId").in(blockedCompanyIds)));

            if (hasText(c.keyword())) {
                String like = "%" + c.keyword().trim().toLowerCase(Locale.ROOT) + "%";
                p.add(cb.or(cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("description")), like)));
            }
            if (c.categoryId() != null) p.add(cb.equal(root.get("category").get("id"), c.categoryId()));
            if (c.companyId() != null) p.add(cb.equal(root.get("companyId"), c.companyId()));
            if (hasText(c.city())) p.add(cb.equal(cb.lower(root.get("city")), c.city().trim().toLowerCase(Locale.ROOT)));
            if (hasText(c.country())) p.add(cb.equal(cb.lower(root.get("country")), c.country().trim().toLowerCase(Locale.ROOT)));
            if (c.workMode() != null) p.add(cb.equal(root.get("workMode"), c.workMode()));
            if (c.jobType() != null) p.add(cb.equal(root.get("jobType"), c.jobType()));
            if (c.experienceLevel() != null) p.add(cb.equal(root.get("experienceLevel"), c.experienceLevel()));
            if (c.minSalary() != null) p.add(cb.greaterThanOrEqualTo(root.get("maxSalary"), c.minSalary()));

            // "has ANY of these skills" as an EXISTS subquery: a plain join would return
            // the same job once per matching skill (duplicates on the page).
            if (c.skillIds() != null && !c.skillIds().isEmpty()) {
                Subquery<Long> sq = query.subquery(Long.class);
                Root<Job> j = sq.from(Job.class);
                Join<Job, JobSkill> skill = j.join("skills");
                sq.select(j.get("id")).where(cb.equal(j.get("id"), root.get("id")), skill.get("id").in(c.skillIds()));
                p.add(cb.exists(sq));
            }
            return cb.and(p.toArray(Predicate[]::new));
        };
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
