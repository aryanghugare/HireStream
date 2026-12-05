package com.aryan.hirestream.company.mapper;

import com.aryan.hirestream.common.dto.CompanyResponse;
import com.aryan.hirestream.company.entity.Company;

public final class CompanyMapper {

    private CompanyMapper() {
    }

    public static CompanyResponse toResponse(Company c) {
        return new CompanyResponse(
                c.getId(), c.getOwnerId(), c.getName(), c.getSlug(), c.getTagline(), c.getDescription(),
                c.getLogoUrl(), c.getCoverImageUrl(), c.getWebsite(), c.getEmail(), c.getPhone(),
                c.getFoundedYear(), c.getCompanySize(), c.getCompanyType(), c.getIndustryType(),
                c.getStatus(), c.getRegistrationNumber(),
                c.getSocialLinks().stream()
                        .map(l -> new CompanyResponse.SocialLink(l.getPlatform(), l.getUrl()))
                        .toList(),
                c.getVerifiedAt(), c.getCreatedAt()
        );
    }
}
