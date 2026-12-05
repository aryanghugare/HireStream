package com.aryan.hirestream.job.mapper;

import com.aryan.hirestream.common.dto.JobCategoryResponse;
import com.aryan.hirestream.common.dto.JobSkillResponse;
import com.aryan.hirestream.common.dto.JobTagResponse;
import com.aryan.hirestream.job.entity.JobCategory;
import com.aryan.hirestream.job.entity.JobSkill;
import com.aryan.hirestream.job.entity.JobTag;

public final class MetadataMapper {

    private MetadataMapper() {
    }

    public static JobCategoryResponse toResponse(JobCategory c) {
        return new JobCategoryResponse(c.getId(), c.getName(), c.getSlug(), c.getDescription(), c.isActive());
    }

    public static JobSkillResponse toResponse(JobSkill s) {
        return new JobSkillResponse(s.getId(), s.getName(), s.getSlug(), s.getCategory(), s.isActive());
    }

    public static JobTagResponse toResponse(JobTag t) {
        return new JobTagResponse(t.getId(), t.getName(), t.getSlug());
    }
}
