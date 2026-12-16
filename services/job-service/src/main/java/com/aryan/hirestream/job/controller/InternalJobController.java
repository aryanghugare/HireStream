package com.aryan.hirestream.job.controller;

import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.job.service.JobService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Service-to-service (application-service, preference-service, ai-service). Not routed by the gateway. Any status. */
@RestController
@RequestMapping("/internal/jobs")
@RequiredArgsConstructor
public class InternalJobController {

    private static final int MAX_BATCH = 100;

    private final JobService jobService;

    @GetMapping("/{jobId}")
    public JobResponse byId(@PathVariable Long jobId) {
        return jobService.getAny(jobId);
    }

    /**
     * The jobs job seekers can see right now (open, deadline not passed, company in good standing),
     * page by page. Used by ai-service to keep its job index for semantic matching up to date.
     */
    @GetMapping("/visible")
    public List<JobResponse> visible(@RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "50") int size) {
        return jobService.visible(page, size);
    }

    /** Batch lookup, e.g. a page of saved jobs with ONE call. Unknown ids are left out of the result. */
    @GetMapping
    public List<JobResponse> byIds(@RequestParam List<Long> ids) {
        if (ids.size() > MAX_BATCH) {
            throw new BadRequestException("At most " + MAX_BATCH + " ids per request");
        }
        return jobService.getAnyByIds(ids);
    }
}
