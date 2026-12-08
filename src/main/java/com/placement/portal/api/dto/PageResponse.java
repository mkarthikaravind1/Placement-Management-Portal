package com.placement.portal.api.dto;

import java.util.List;
import java.util.function.Function;

// One page of a list. page is 0-based.
public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {

    public static final int MAX_SIZE = 100;

    // Cuts one page out of an already filtered and sorted list and maps it to DTOs
    public static <E, T> PageResponse<T> of(List<E> all, int page, int size, Function<E, T> mapper) {
        int pageSize = Math.min(Math.max(size, 1), MAX_SIZE);
        int pageNo = Math.max(page, 0);
        int totalPages = (int) Math.ceil(all.size() / (double) pageSize);
        int from = Math.min(pageNo * pageSize, all.size());
        List<T> items = all.subList(from, Math.min(from + pageSize, all.size())).stream().map(mapper).toList();
        return new PageResponse<>(items, pageNo, pageSize, all.size(), totalPages);
    }
}
