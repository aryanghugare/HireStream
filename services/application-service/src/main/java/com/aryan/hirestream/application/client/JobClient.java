package com.aryan.hirestream.application.client;

import com.aryan.hirestream.common.dto.JobResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "job-service", path = "/internal/jobs")
public interface JobClient {

    @GetMapping("/{jobId}")
    JobResponse byId(@PathVariable("jobId") Long jobId);
}
