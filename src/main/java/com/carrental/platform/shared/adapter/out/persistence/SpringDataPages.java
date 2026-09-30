package com.carrental.platform.shared.adapter.out.persistence;

import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.function.Function;

/**
 * Traduction entre la pagination du domaine (PageQuery / PageResult)
 * et celle de Spring Data (Pageable / Page), pour les adapters de persistance.
 */
public final class SpringDataPages {

    private SpringDataPages() {
    }

    /**
     * ⚠️ Un tri est obligatoire : sans ORDER BY, PostgreSQL ne garantit pas l'ordre
     * des lignes, et une même ligne pourrait apparaître sur deux pages (ou aucune).
     */
    public static Pageable toPageable(PageQuery query, Sort sort) {
        return PageRequest.of(query.page(), query.size(), sort);
    }

    public static <E, D> PageResult<D> toPageResult(Page<E> page, Function<? super E, ? extends D> mapper) {
        return new PageResult<>(page.getContent().stream().<D>map(mapper).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements());
    }
}
