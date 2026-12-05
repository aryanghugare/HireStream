package com.aryan.hirestream.common.dto;

/** Job metadata, also embedded in JobResponse (shared with other services). */
public record JobSkillResponse(Long id, String name, String slug, com.aryan.hirestream.common.enums.SkillCategory category, boolean active) {
}
