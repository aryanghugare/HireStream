package com.aryan.hirestream.ai.client;

import com.aryan.hirestream.common.dto.ResumeResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "resume-service", path = "/internal/resumes")
public interface ResumeClient {

    /** 404 unless the resume exists, is active and belongs to candidateId. */
    @GetMapping("/{resumeId}")
    ResumeResponse byIdForCandidate(@PathVariable("resumeId") Long resumeId, @RequestParam("candidateId") Long candidateId);
}
