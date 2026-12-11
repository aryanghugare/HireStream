package com.aryan.hirestream.company.service;

import com.aryan.hirestream.common.dto.CompanyResponse;
import com.aryan.hirestream.common.dto.PageResponse;
import com.aryan.hirestream.common.enums.CompanyStatus;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.company.entity.Company;
import com.aryan.hirestream.company.mapper.CompanyMapper;
import com.aryan.hirestream.company.repository.CompanyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static com.aryan.hirestream.common.enums.CompanyStatus.*;

/** Admin moderation of companies: verify, reject, suspend, reactivate. */
@Service
@RequiredArgsConstructor
public class AdminCompanyService {

    /** Allowed status changes: from -> {to}. Anything else is rejected. */
    static final Map<CompanyStatus, Set<CompanyStatus>> TRANSITIONS = Map.of(
            PENDING_VERIFICATION, Set.of(ACTIVE, REJECTED),
            ACTIVE, Set.of(SUSPENDED),
            SUSPENDED, Set.of(ACTIVE),
            REJECTED, Set.of()   // the employer must edit and resubmit (goes back to PENDING_VERIFICATION)
    );

    private static final int MAX_PAGE_SIZE = 100;

    private final CompanyRepository companyRepository;
    private final CompanyService companyService;

    @Transactional(readOnly = true)
    public PageResponse<CompanyResponse> list(CompanyStatus status, String keyword, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return PageResponse.from(companyRepository.search(status, null, kw, pageable), CompanyMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public CompanyResponse get(Long companyId) {
        return CompanyMapper.toResponse(companyService.find(companyId));
    }

    @Transactional
    public CompanyResponse changeStatus(Long companyId, CompanyStatus target) {
        Company company = companyService.find(companyId);
        CompanyStatus current = company.getStatus();
        if (!TRANSITIONS.getOrDefault(current, Set.of()).contains(target)) {
            throw new BadRequestException("Cannot change company status from " + current + " to " + target);
        }
        company.setStatus(target);
        if (target == ACTIVE && current == PENDING_VERIFICATION) {
            company.setVerifiedAt(Instant.now());   // first verification, or re-verification after a rename
        }
        return CompanyMapper.toResponse(companyRepository.save(company));
    }
}
