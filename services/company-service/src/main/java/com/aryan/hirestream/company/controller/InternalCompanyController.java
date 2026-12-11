package com.aryan.hirestream.company.controller;

import com.aryan.hirestream.common.dto.CompanyResponse;
import com.aryan.hirestream.common.enums.CompanyStatus;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.company.mapper.CompanyMapper;
import com.aryan.hirestream.company.repository.CompanyRepository;
import com.aryan.hirestream.company.service.CompanyService;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Service-to-service API (Feign from job-service / application-service). Not routed by the gateway.
 * Returns all statuses: the caller decides (e.g. job-service only lets ACTIVE companies post jobs).
 */
@RestController
@RequestMapping("/internal/companies")
@RequiredArgsConstructor
public class InternalCompanyController {

    private static final int MAX_BATCH = 100;

    private final CompanyService companyService;
    private final CompanyRepository companyRepository;

    @GetMapping("/{companyId}")
    @Transactional(readOnly = true)
    public CompanyResponse byId(@PathVariable Long companyId) {
        return CompanyMapper.toResponse(companyService.find(companyId));
    }

    @GetMapping("/owner/{ownerId}")
    @Transactional(readOnly = true)
    public CompanyResponse byOwner(@PathVariable Long ownerId) {
        return CompanyMapper.toResponse(companyService.findByOwner(ownerId));
    }

    /** Ids of once-verified companies that are not ACTIVE now: job-service hides their jobs. */
    @GetMapping("/blocked-ids")
    @Transactional(readOnly = true)
    public List<Long> blockedIds() {
        return companyRepository.findBlockedIds(CompanyStatus.ACTIVE);
    }

    /** Batch lookup, e.g. to show company names on a page of 20 jobs with ONE call instead of 20. */
    @GetMapping
    @Transactional(readOnly = true)
    public List<CompanyResponse> byIds(@RequestParam List<Long> ids) {
        if (ids.size() > MAX_BATCH) {
            throw new BadRequestException("At most " + MAX_BATCH + " ids per request");
        }
        return companyRepository.findAllById(ids).stream().map(CompanyMapper::toResponse).toList();
    }
}
