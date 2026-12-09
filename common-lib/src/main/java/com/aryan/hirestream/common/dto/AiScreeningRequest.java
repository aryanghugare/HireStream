package com.aryan.hirestream.common.dto;

/** application-service -> ai-service: screen this resume against this job. */
public record AiScreeningRequest(JobResponse job, ResumeResponse resume) {
}
