package com.aryan.hirestream.ai.client;

import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;

import com.aryan.hirestream.common.dto.JobResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "job-service", path = "/internal/jobs")
public interface JobClient {

    @GetMapping("/{jobId}")
    JobResponse byId(@PathVariable("jobId") Long jobId);

    /** Unknown ids are left out; any status (filter here). At most 100 ids. */
    @GetMapping
    List<JobResponse> byIds(@RequestParam("ids") List<Long> ids);

    /** Jobs seekers can see now, one page at a time (empty list = no more). */
    @GetMapping("/visible")
    List<JobResponse> visible(@RequestParam("page") int page, @RequestParam("size") int size);
}
