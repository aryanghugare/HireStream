package com.aryan.hirestream.preference.dto;

import com.aryan.hirestream.common.dto.JobResponse;

import java.time.Instant;

/**
 * One saved job.
 *
 * @param available true = still open for applications, false = closed/expired/deleted,
 *                  null = unknown (job-service was unreachable)
 * @param job       live job details; null if the job was deleted or job-service was unreachable
 */
public record SavedJobResponse(
        Long id,
        Long jobId,
        String jobTitle,
        String companyName,
        Instant savedAt,
        Boolean available,
        JobResponse job
) {
}
