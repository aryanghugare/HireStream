package com.aryan.hirestream.job.client;

import com.aryan.hirestream.common.dto.CompanyResponse;
import com.aryan.hirestream.common.enums.CompanyStatus;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.common.exception.ServiceUnavailableException;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Wraps CompanyClient and turns Feign errors into our exceptions:
 * - writes (post/publish a job) must know the company -> 400 / 503
 * - reads (show company name on jobs) degrade gracefully -> empty map
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CompanyLookup {

    private final CompanyClient companyClient;

    /** The employer's company, which must be ACTIVE (verified) to post or publish jobs. */
    public CompanyResponse activeCompanyOf(Long employerId) {
        CompanyResponse company;
        try {
            company = companyClient.byOwner(employerId);
        } catch (FeignException.NotFound e) {
            throw new BadRequestException("Create your company before posting jobs");
        } catch (FeignException e) {
            log.warn("company-service call failed: {}", e.getMessage());
            throw new ServiceUnavailableException("Company service is unavailable, try again later");
        }
        if (company.status() != CompanyStatus.ACTIVE) {
            throw new BadRequestException("Your company must be verified by an admin before posting jobs (status: "
                    + company.status() + ")");
        }
        return company;
    }

    /** Company id -> company, for display. Returns an empty map if company-service is down. */
    public Map<Long, CompanyResponse> byIds(Collection<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        try {
            return companyClient.byIds(ids).stream()
                    .collect(Collectors.toMap(CompanyResponse::id, Function.identity()));
        } catch (FeignException e) {
            log.warn("company-service unavailable, returning jobs without company details: {}", e.getMessage());
            return Map.of();
        }
    }
}
