package com.aryan.hirestream.job.mapper;

import com.aryan.hirestream.common.dto.CompanyResponse;
import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.common.dto.JobSkillResponse;
import com.aryan.hirestream.common.dto.JobTagResponse;
import com.aryan.hirestream.job.entity.Job;

import java.util.Comparator;

public final class JobMapper {

    private JobMapper() {
    }

    /** company may be null (company-service unreachable): the job is still returned. */
    public static JobResponse toResponse(Job j, CompanyResponse company) {
        return new JobResponse(
                j.getId(), j.getTitle(), j.getDescription(), j.getRequirements(), j.getResponsibilities(), j.getBenefits(),
                j.getCompanyId(),
                company == null ? null : company.name(),
                company == null ? null : company.logoUrl(),
                company == null ? null : company.status(),
                j.getEmployerId(),
                MetadataMapper.toResponse(j.getCategory()),
                j.getSkills().stream().map(MetadataMapper::toResponse).sorted(Comparator.comparing(JobSkillResponse::name)).toList(),
                j.getTags().stream().map(MetadataMapper::toResponse).sorted(Comparator.comparing(JobTagResponse::name)).toList(),
                j.getCity(), j.getState(), j.getCountry(),
                j.getWorkMode(), j.getJobType(), j.getExperienceLevel(),
                j.getMinSalary(), j.getMaxSalary(), j.getCurrency(),
                j.getOpenings(), j.getApplicationDeadline(), j.getStatus(),
                j.getPublishedAt(), j.getClosedAt(), j.getCreatedAt()
        );
    }
}
