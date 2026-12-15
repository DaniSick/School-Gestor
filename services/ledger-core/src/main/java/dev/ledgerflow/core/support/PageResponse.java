package dev.ledgerflow.core.support;

import java.util.List;

/** One page of a collection; {@code lastPage} is 1 when the collection is empty. */
public record PageResponse<T>(List<T> data, int page, int size, long total, long lastPage) {

    public static <T> PageResponse<T> of(List<T> data, PageRequest request, long total) {
        long lastPage = Math.max(1, Math.ceilDiv(total, (long) request.size()));
        return new PageResponse<>(data, request.page(), request.size(), total, lastPage);
    }
}
