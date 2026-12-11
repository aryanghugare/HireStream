package com.aryan.hirestream.application.client;

import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import com.aryan.hirestream.common.exception.ServiceUnavailableException;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Feign calls with consistent error mapping: 404 from the other service -> 404/400 here, anything else -> 503. */
@Component
@RequiredArgsConstructor
@Slf4j
public class RemoteLookups {

    private final JobClient jobClient;
    private final ResumeClient resumeClient;
    private final UserClient userClient;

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

    /** For applying: the candidate's active resume (given id, or their default when resumeId is null). */
    public ResumeResponse resumeOf(Long candidateId, Long resumeId) {
        try {
            return resumeId == null ? resumeClient.defaultOf(candidateId)
                    : resumeClient.byIdForCandidate(resumeId, candidateId, false);
        } catch (FeignException.NotFound e) {
            throw new BadRequestException(resumeId == null
                    ? "Create a resume before applying"
                    : "Resume " + resumeId + " not found in your resumes");
        } catch (FeignException e) {
            log.warn("resume-service call failed: {}", e.getMessage());
            throw new ServiceUnavailableException("Resume service is unavailable, try again later");
        }
    }

    /**
     * The resume an existing application was sent with, read live. Also finds a resume the candidate
     * has deleted since. Only used for applications made before resumes were copied at apply time.
     */
    public ResumeResponse submittedResume(Long candidateId, Long resumeId) {
        try {
            return resumeClient.byIdForCandidate(resumeId, candidateId, true);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("The resume attached to this application is no longer available");
        } catch (FeignException e) {
            log.warn("resume-service call failed: {}", e.getMessage());
            throw new ServiceUnavailableException("Resume service is unavailable, try again later");
        }
    }

    /** Candidate's full name; empty if user-service is down (the caller falls back to other data). */
    public Optional<String> fullName(Long userId) {
        try {
            return Optional.ofNullable(userClient.byId(userId).fullName());
        } catch (FeignException e) {
            log.warn("user-service call failed, using fallback name: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
