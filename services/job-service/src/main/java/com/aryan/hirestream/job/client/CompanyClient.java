package com.aryan.hirestream.job.client;

import com.aryan.hirestream.common.dto.CompanyResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collection;
import java.util.List;

/** Feign client for company-service's /internal API (looked up in Eureka by name). */
@FeignClient(name = "company-service", path = "/internal/companies")
public interface CompanyClient {

    @GetMapping("/owner/{ownerId}")
    CompanyResponse byOwner(@PathVariable("ownerId") Long ownerId);

    @GetMapping("/blocked-ids")
    List<Long> blockedIds();

    @GetMapping
    List<CompanyResponse> byIds(@RequestParam("ids") Collection<Long> ids);
}
