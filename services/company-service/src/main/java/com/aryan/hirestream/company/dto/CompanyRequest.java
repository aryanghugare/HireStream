package com.aryan.hirestream.company.dto;

import com.aryan.hirestream.common.enums.CompanySize;
import com.aryan.hirestream.common.enums.CompanyType;
import com.aryan.hirestream.common.enums.IndustryType;
import com.aryan.hirestream.common.enums.SocialPlatform;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

/** Create / full update of the employer's company. */
public record CompanyRequest(
        @NotBlank(message = "name is required")
        @Size(max = 150, message = "name must be at most 150 characters")
        String name,

        @Size(max = 200, message = "tagline must be at most 200 characters")
        String tagline,

        @Size(max = 5000, message = "description must be at most 5000 characters")
        String description,

        @Pattern(regexp = "^https?://.*", message = "logoUrl must be an http(s) URL")
        @Size(max = 500)
        String logoUrl,

        @Pattern(regexp = "^https?://.*", message = "coverImageUrl must be an http(s) URL")
        @Size(max = 500)
        String coverImageUrl,

        @Pattern(regexp = "^https?://.*", message = "website must be an http(s) URL")
        @Size(max = 500)
        String website,

        @Email(message = "email must be valid")
        String email,

        @Size(max = 20, message = "phone must be at most 20 characters")
        String phone,

        @Min(value = 1800, message = "foundedYear must be 1800 or later")
        @Max(value = 2100, message = "foundedYear is invalid")
        Integer foundedYear,

        @NotNull(message = "companySize is required")
        CompanySize companySize,

        @NotNull(message = "companyType is required")
        CompanyType companyType,

        @NotNull(message = "industryType is required")
        IndustryType industryType,

        @Size(max = 50, message = "registrationNumber must be at most 50 characters")
        String registrationNumber,

        @Size(max = 10, message = "at most 10 social links")
        List<@Valid SocialLinkRequest> socialLinks
) {
    public record SocialLinkRequest(
            @NotNull(message = "platform is required")
            SocialPlatform platform,

            @NotBlank(message = "url is required")
            @Pattern(regexp = "^https?://.*", message = "url must be an http(s) URL")
            @Size(max = 500)
            String url
    ) {
    }
}
