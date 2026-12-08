package com.aryan.hirestream.preference.client;

import com.aryan.hirestream.common.dto.JobResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "job-service", path = "/internal/jobs")
public interface JobClient {

    @GetMapping("/{jobId}")
    JobResponse byId(@PathVariable("jobId") Long jobId);

    /** Unknown ids are left out of the result. Max 100 ids. */
    @GetMapping
    List<JobResponse> byIds(@RequestParam("ids") List<Long> ids);
}
