package com.carrental.platform.shared.domain.pagination;

import java.util.List;
import java.util.function.Function;

/**
 * Une page de résultats + les informations pour naviguer vers les autres pages.
 */
public record PageResult<T>(List<T> content, int page, int size, long totalElements) {

    public PageResult {
        content = List.copyOf(content);
    }

    public int totalPages() {
        return (int) ((totalElements + size - 1) / size);
    }

    /**
     * Convertit le contenu (ex. entité → domaine, domaine → DTO) en gardant la pagination.
     */
    public <R> PageResult<R> map(Function<? super T, ? extends R> mapper) {
        return new PageResult<>(content.stream().<R>map(mapper).toList(), page, size, totalElements);
    }
}
