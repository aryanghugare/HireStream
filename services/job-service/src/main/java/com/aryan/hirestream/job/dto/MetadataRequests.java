package com.aryan.hirestream.job.dto;

import com.aryan.hirestream.common.enums.SkillCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Admin create/update bodies for job metadata. */
public final class MetadataRequests {

    private MetadataRequests() {
    }

    public record CategoryRequest(
            @NotBlank(message = "name is required") @Size(max = 100) String name,
            @Size(max = 500) String description,
            Boolean active
    ) {
    }

    public record SkillRequest(
            @NotBlank(message = "name is required") @Size(max = 100) String name,
            SkillCategory category,
            Boolean active
    ) {
    }

    public record TagRequest(
            @NotBlank(message = "name is required") @Size(max = 60) String name
    ) {
    }
}
