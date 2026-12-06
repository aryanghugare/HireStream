package com.aryan.hirestream.resume.dto;

import com.aryan.hirestream.common.enums.ResumeTemplate;
import com.aryan.hirestream.common.enums.ResumeVisibility;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class ResumeRequests {

    private ResumeRequests() {
    }

    /** Create, or update the resume's own fields. */
    public record ResumeRequest(
            @NotBlank(message = "title is required") @Size(max = 100) String title,
            @Size(max = 3000, message = "summary must be at most 3000 characters") String summary,
            ResumeTemplate template,
            ResumeVisibility visibility
    ) {
    }

    public record PersonalInfoRequest(
            @Size(max = 60) String firstName,
            @Size(max = 60) String lastName,
            @Size(max = 150) String headline,
            @Email(message = "email must be valid") String email,
            @Size(max = 20) String phone,
            @Size(max = 100) String city,
            @Size(max = 100) String country,
            @Pattern(regexp = "^https?://.*", message = "linkedinUrl must be an http(s) URL") @Size(max = 300) String linkedinUrl,
            @Pattern(regexp = "^https?://.*", message = "githubUrl must be an http(s) URL") @Size(max = 300) String githubUrl,
            @Pattern(regexp = "^https?://.*", message = "portfolioUrl must be an http(s) URL") @Size(max = 300) String portfolioUrl
    ) {
    }
}
