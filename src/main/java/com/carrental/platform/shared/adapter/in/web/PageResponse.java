package com.carrental.platform.shared.adapter.in.web;

import com.carrental.platform.shared.domain.pagination.PageResult;

import java.util.List;
import java.util.function.Function;

/**
 * DTO JSON d'une page, commun à toutes les listes paginées de l'API :
 * <pre>
 * { "content": [...], "page": 0, "size": 20, "totalElements": 42, "totalPages": 3 }
 * </pre>
 */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <D, T> PageResponse<T> from(PageResult<D> result, Function<? super D, ? extends T> mapper) {
        PageResult<T> mapped = result.map(mapper);
        return new PageResponse<>(mapped.content(), mapped.page(), mapped.size(),
                mapped.totalElements(), mapped.totalPages());
    }
}
