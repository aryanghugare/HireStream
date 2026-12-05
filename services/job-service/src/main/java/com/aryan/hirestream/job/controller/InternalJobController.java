package com.aryan.hirestream.job.controller;

import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.job.service.JobService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Service-to-service (application-service, ai-service). Not routed by the gateway. Any status. */
@RestController
@RequestMapping("/internal/jobs")
@RequiredArgsConstructor
public class InternalJobController {

    private final JobService jobService;

    @GetMapping("/{jobId}")
    public JobResponse byId(@PathVariable Long jobId) {
        return jobService.getAny(jobId);
    }
}
