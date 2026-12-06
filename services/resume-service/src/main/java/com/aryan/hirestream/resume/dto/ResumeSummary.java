package com.aryan.hirestream.resume.dto;

import com.aryan.hirestream.common.enums.ResumeTemplate;
import com.aryan.hirestream.common.enums.ResumeVisibility;

import java.time.Instant;

/** Light item for the "My resumes" list (no sections). */
public record ResumeSummary(Long id, String title, String headline, ResumeTemplate template,
                            ResumeVisibility visibility, boolean isDefault, Instant updatedAt) {
}
