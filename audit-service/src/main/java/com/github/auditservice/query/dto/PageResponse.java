package com.github.auditservice.query.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Стабильный контракт страницы для query API
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last) {

    /**
     * Сборка контракта страницы из Spring Data страницы.
     *
     * @param page исходная страница Spring Data
     * @param <T> тип элемента страницы
     * @return контракт страницы {@link PageResponse}
     */
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast());
    }
}
