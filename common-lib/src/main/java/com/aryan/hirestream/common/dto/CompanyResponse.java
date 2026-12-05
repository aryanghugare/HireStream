package com.aryan.hirestream.common.dto;

import com.aryan.hirestream.common.enums.*;

import java.time.Instant;
import java.util.List;

/** Company as returned to clients and to other services via Feign (e.g. job-service). */
public record CompanyResponse(
        Long id,
        Long ownerId,
        String name,
        String slug,
        String tagline,
        String description,
        String logoUrl,
        String coverImageUrl,
        String website,
        String email,
        String phone,
        Integer foundedYear,
        CompanySize companySize,
        CompanyType companyType,
        IndustryType industryType,
        CompanyStatus status,
        String registrationNumber,
        List<SocialLink> socialLinks,
        Instant verifiedAt,
        Instant createdAt
) {
    public record SocialLink(SocialPlatform platform, String url) {
    }
}
