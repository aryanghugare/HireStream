package com.aryan.hirestream.preference.client;

import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import com.aryan.hirestream.common.exception.ServiceUnavailableException;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** job-service calls with consistent error mapping. */
@Component
@RequiredArgsConstructor
@Slf4j
public class JobLookup {

    private final JobClient jobClient;

    /** For saving: 404 if the job doesn't exist, 503 if job-service is down. */
    public JobResponse job(Long jobId) {
        try {
            return jobClient.byId(jobId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Job not found with id " + jobId);
        } catch (FeignException e) {
            log.warn("job-service call failed: {}", e.getMessage());
            throw new ServiceUnavailableException("Job service is unavailable, try again later");
        }
    }

    /**
     * For listing: jobs by id, or empty if job-service is down, so the saved list still loads
     * (from the stored snapshots) instead of failing.
     */
    public Optional<Map<Long, JobResponse>> byIds(List<Long> jobIds) {
        if (jobIds.isEmpty()) {
            return Optional.of(Map.of());
        }
        try {
            return Optional.of(jobClient.byIds(jobIds).stream()
                    .collect(Collectors.toMap(JobResponse::id, Function.identity())));
        } catch (FeignException e) {
            log.warn("job-service batch call failed, showing saved snapshots only: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
