package com.aryan.hirestream.job.dto;

import com.aryan.hirestream.common.enums.ExperienceLevel;
import com.aryan.hirestream.common.enums.JobType;
import com.aryan.hirestream.common.enums.WorkMode;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Create / full update of a job posting. */
public record JobRequest(
        @NotBlank(message = "title is required") @Size(max = 150) String title,
        @NotBlank(message = "description is required") @Size(max = 20000) String description,
        @Size(max = 10000) String requirements,
        @Size(max = 10000) String responsibilities,
        @Size(max = 10000) String benefits,

        @NotNull(message = "categoryId is required") Long categoryId,
        @Size(max = 30, message = "at most 30 skills") List<@NotNull Long> skillIds,
        @Size(max = 10, message = "at most 10 tags") List<@NotNull Long> tagIds,

        @Size(max = 100) String city,
        @Size(max = 100) String state,
        @Size(max = 100) String country,

        @NotNull(message = "workMode is required") WorkMode workMode,
        @NotNull(message = "jobType is required") JobType jobType,
        @NotNull(message = "experienceLevel is required") ExperienceLevel experienceLevel,

        @PositiveOrZero(message = "minSalary must be >= 0") BigDecimal minSalary,
        @PositiveOrZero(message = "maxSalary must be >= 0") BigDecimal maxSalary,
        @Pattern(regexp = "^[A-Z]{3}$", message = "currency must be a 3-letter code like INR") String currency,

        @Min(value = 1, message = "openings must be at least 1") @Max(1000) Integer openings,
        @FutureOrPresent(message = "applicationDeadline cannot be in the past") LocalDate applicationDeadline
) {
}
