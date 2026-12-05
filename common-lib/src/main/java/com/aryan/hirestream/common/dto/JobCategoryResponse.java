package com.aryan.hirestream.common.dto;

/** Job metadata, also embedded in JobResponse (shared with other services). */
public record JobCategoryResponse(Long id, String name, String slug, String description, boolean active) {
}
