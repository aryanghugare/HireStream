package com.aryan.hirestream.application.client;

import com.aryan.hirestream.common.dto.ResumeResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "resume-service", path = "/internal/resumes")
public interface ResumeClient {

    /** 404 unless the resume exists and belongs to candidateId; a deleted resume only with includeDeleted. */
    @GetMapping("/{resumeId}")
    ResumeResponse byIdForCandidate(@PathVariable("resumeId") Long resumeId,
                                    @RequestParam("candidateId") Long candidateId,
                                    @RequestParam("includeDeleted") boolean includeDeleted);

    @GetMapping("/default")
    ResumeResponse defaultOf(@RequestParam("candidateId") Long candidateId);
}
