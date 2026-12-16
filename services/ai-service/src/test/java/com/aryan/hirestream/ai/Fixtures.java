package com.aryan.hirestream.ai;

import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.common.dto.JobSkillResponse;
import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.common.enums.CompanyStatus;
import com.aryan.hirestream.common.enums.ExperienceLevel;
import com.aryan.hirestream.common.enums.JobStatus;
import com.aryan.hirestream.common.enums.JobType;
import com.aryan.hirestream.common.enums.ProficiencyLevel;
import com.aryan.hirestream.common.enums.SkillCategory;
import com.aryan.hirestream.common.enums.WorkMode;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/** Small builders for the DTOs the AI tests need. */
public final class Fixtures {

    private Fixtures() {
    }

    public static JobResponse job(long id, String title, String... skills) {
        return job(id, title, JobStatus.OPEN, CompanyStatus.ACTIVE, null, skills);
    }

    public static JobResponse job(long id, String title, JobStatus status, CompanyStatus companyStatus,
                                  LocalDate deadline, String... skills) {
        List<JobSkillResponse> skillList = Arrays.stream(skills)
                .map(s -> new JobSkillResponse((long) s.hashCode(), s, s.toLowerCase(), SkillCategory.OTHER, true))
                .toList();
        return new JobResponse(id, title, "Build backend services.", "3+ years", "Own the API", null,
                10L, "Acme", null, companyStatus, 2L, null, skillList, List.of(),
                "Pune", null, "India", WorkMode.HYBRID, JobType.FULL_TIME, ExperienceLevel.MID_LEVEL,
                null, null, "INR", 1, deadline, status, Instant.parse("2026-12-01T00:00:00Z"), null,
                Instant.parse("2026-12-01T00:00:00Z"));
    }

    public static ResumeResponse resume(long id, String... skills) {
        List<ResumeResponse.Skill> skillList = Arrays.stream(skills)
                .map(s -> new ResumeResponse.Skill(null, s, ProficiencyLevel.ADVANCED, 3)).toList();
        ResumeResponse.PersonalInfo info = new ResumeResponse.PersonalInfo("Kiran", "Rao", "Backend developer",
                "kiran@example.com", "+91 98765 43210", "Pune", "India", null, null, null);
        ResumeResponse.WorkExperience exp = new ResumeResponse.WorkExperience(1L, "Beta Corp", "Java Developer",
                JobType.FULL_TIME, "Pune", LocalDate.of(2021, 1, 1), null, true, "Spring Boot services",
                List.of("Java", "Spring Boot"), 0);
        return new ResumeResponse(id, 7L, "My resume", "Java developer with Kafka experience.", null, null, null,
                true, info, List.of(exp), List.of(), List.of(), skillList, List.of(),
                Instant.parse("2026-12-01T00:00:00Z"), Instant.parse("2026-12-01T00:00:00Z"));
    }
}
