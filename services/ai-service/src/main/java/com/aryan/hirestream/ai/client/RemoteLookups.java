package com.aryan.hirestream.ai.client;

import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.common.enums.JobStatus;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import com.aryan.hirestream.common.exception.ServiceUnavailableException;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Reads the real resume / job instead of trusting text sent by the client (the reference took
 * resume content and skills straight from the request body).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RemoteLookups {

    private final ResumeClient resumeClient;
    private final JobClient jobClient;

    /** The caller's own resume; someone else's id gives the same 404 as a missing one. */
    public ResumeResponse ownResume(Long candidateId, Long resumeId) {
        try {
            return resumeClient.byIdForCandidate(resumeId, candidateId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Resume not found with id " + resumeId);
        } catch (FeignException e) {
            log.warn("resume-service call failed: {}", e.getMessage());
            throw new ServiceUnavailableException("Resume service is unavailable, try again later");
        }
    }

    /** The candidate's default resume (used when they don't pick one). */
    public ResumeResponse defaultResume(Long candidateId) {
        try {
            return resumeClient.defaultOf(candidateId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("You have no resume yet: create one to get job recommendations");
        } catch (FeignException e) {
            log.warn("resume-service call failed: {}", e.getMessage());
            throw new ServiceUnavailableException("Resume service is unavailable, try again later");
        }
    }

    /** A job visible to candidates: draft/closed jobs give 404 so their ids don't leak. */
    public JobResponse openJob(Long jobId) {
        JobResponse job;
        try {
            job = jobClient.byId(jobId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Job not found with id " + jobId);
        } catch (FeignException e) {
            log.warn("job-service call failed: {}", e.getMessage());
            throw new ServiceUnavailableException("Job service is unavailable, try again later");
        }
        if (job.status() != JobStatus.OPEN || !job.companyAllowed()) {
            throw new ResourceNotFoundException("Job not found with id " + jobId);
        }
        return job;
    }
}
