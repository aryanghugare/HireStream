package com.aryan.hirestream.common.dto;

/** Job metadata, also embedded in JobResponse (shared with other services). */
public record JobTagResponse(Long id, String name, String slug) {
}
