package com.carrental.platform;

import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;

import java.util.List;

/**
 * Pagination en mémoire pour les faux repositories des tests unitaires.
 */
public final class FakePages {

    private FakePages() {
    }

    public static <T> PageResult<T> slice(List<T> all, PageQuery query) {
        int from = Math.min(query.page() * query.size(), all.size());
        int to = Math.min(from + query.size(), all.size());
        return new PageResult<>(all.subList(from, to), query.page(), query.size(), all.size());
    }
}
