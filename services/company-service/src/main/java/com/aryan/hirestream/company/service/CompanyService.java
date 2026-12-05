package com.aryan.hirestream.company.service;

import com.aryan.hirestream.common.dto.CompanyResponse;
import com.aryan.hirestream.common.dto.PageResponse;
import com.aryan.hirestream.common.enums.CompanyStatus;
import com.aryan.hirestream.common.enums.IndustryType;
import com.aryan.hirestream.common.exception.ConflictException;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import com.aryan.hirestream.company.dto.CompanyRequest;
import com.aryan.hirestream.company.entity.Company;
import com.aryan.hirestream.company.entity.SocialLink;
import com.aryan.hirestream.company.mapper.CompanyMapper;
import com.aryan.hirestream.company.repository.CompanyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class CompanyService {

    private static final int MAX_PAGE_SIZE = 100;

    private final CompanyRepository companyRepository;

    /** Employer registers their company. Starts as PENDING_VERIFICATION until an admin verifies it. */
    @Transactional
    public CompanyResponse create(Long ownerId, CompanyRequest req) {
        if (companyRepository.existsByOwnerId(ownerId)) {
            throw new ConflictException("You already have a company");
        }
        String name = req.name().trim();
        if (companyRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("A company with this name already exists");
        }
        String regNo = blankToNull(req.registrationNumber());
        if (regNo != null && companyRepository.existsByRegistrationNumber(regNo)) {
            throw new ConflictException("A company with this registration number already exists");
        }

        Company company = new Company();
        company.setOwnerId(ownerId);
        company.setSlug(uniqueSlug(name));
        company.setStatus(CompanyStatus.PENDING_VERIFICATION);
        apply(company, req);
        return save(company);
    }

    @Transactional(readOnly = true)
    public CompanyResponse getMine(Long ownerId) {
        return CompanyMapper.toResponse(findByOwner(ownerId));
    }

    @Transactional
    public CompanyResponse updateMine(Long ownerId, CompanyRequest req) {
        Company company = findByOwner(ownerId);
        String name = req.name().trim();
        if (companyRepository.existsByNameIgnoreCaseAndIdNot(name, company.getId())) {
            throw new ConflictException("A company with this name already exists");
        }
        String regNo = blankToNull(req.registrationNumber());
        if (regNo != null && companyRepository.existsByRegistrationNumberAndIdNot(regNo, company.getId())) {
            throw new ConflictException("A company with this registration number already exists");
        }
        if (!company.getName().equalsIgnoreCase(name)) {
            company.setSlug(uniqueSlug(name));
        }
        apply(company, req);
        // A rejected company that is edited goes back into the admin's verification queue.
        if (company.getStatus() == CompanyStatus.REJECTED) {
            company.setStatus(CompanyStatus.PENDING_VERIFICATION);
        }
        return save(company);
    }

    /**
     * Public profile. Only ACTIVE (verified) companies are visible to others;
     * the owner can always see their own.
     */
    @Transactional(readOnly = true)
    public CompanyResponse getVisible(Long companyId, Long viewerId) {
        Company company = find(companyId);
        if (company.getStatus() != CompanyStatus.ACTIVE && !company.getOwnerId().equals(viewerId)) {
            throw new ResourceNotFoundException("Company not found with id " + companyId);
        }
        return CompanyMapper.toResponse(company);
    }

    /** Browse verified companies. */
    @Transactional(readOnly = true)
    public PageResponse<CompanyResponse> searchActive(String keyword, IndustryType industry, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE), Sort.by("name"));
        return PageResponse.from(
                companyRepository.search(CompanyStatus.ACTIVE, industry, blankToNull(keyword), pageable),
                CompanyMapper::toResponse);
    }

    public Company find(Long companyId) {
        return companyRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with id " + companyId));
    }

    public Company findByOwner(Long ownerId) {
        return companyRepository.findByOwnerId(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("You have not created a company yet"));
    }

    private CompanyResponse save(Company company) {
        try {
            // flush so unique-constraint races surface here as 409 instead of a 500 at commit
            return CompanyMapper.toResponse(companyRepository.saveAndFlush(company));
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("Company name, slug or registration number already in use");
        }
    }

    private static void apply(Company c, CompanyRequest req) {
        c.setName(req.name().trim());
        c.setTagline(req.tagline());
        c.setDescription(req.description());
        c.setLogoUrl(req.logoUrl());
        c.setCoverImageUrl(req.coverImageUrl());
        c.setWebsite(req.website());
        c.setEmail(req.email());
        c.setPhone(req.phone());
        c.setFoundedYear(req.foundedYear());
        c.setCompanySize(req.companySize());
        c.setCompanyType(req.companyType());
        c.setIndustryType(req.industryType());
        c.setRegistrationNumber(blankToNull(req.registrationNumber()));
        List<SocialLink> links = req.socialLinks() == null ? List.of() : req.socialLinks().stream()
                .filter(Objects::nonNull)
                .map(l -> new SocialLink(l.platform(), l.url()))
                .toList();
        c.getSocialLinks().clear();
        c.getSocialLinks().addAll(links);
    }

    /** "Acme Labs, Inc." -> "acme-labs-inc"; adds -2, -3, ... if taken. */
    String uniqueSlug(String name) {
        String base = slugify(name);
        String slug = base;
        int n = 2;
        while (companyRepository.existsBySlug(slug)) {
            slug = base + "-" + n++;
        }
        return slug;
    }

    static String slugify(String name) {
        String ascii = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String slug = ascii.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        return slug.isEmpty() ? "company" : slug;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
