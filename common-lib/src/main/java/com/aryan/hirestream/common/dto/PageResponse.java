package com.aryan.hirestream.common.dto;

import java.util.List;
import java.util.function.Function;

/**
 * Stable JSON shape for paginated lists (instead of serialising Spring Data's Page directly).
 * page is 0-based.
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {

    public static <E, T> PageResponse<T> from(org.springframework.data.domain.Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }
}
