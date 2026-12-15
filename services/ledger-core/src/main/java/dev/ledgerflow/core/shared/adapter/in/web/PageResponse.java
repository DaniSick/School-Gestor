package dev.ledgerflow.core.shared.adapter.in.web;

import dev.ledgerflow.core.shared.domain.Page;
import dev.ledgerflow.core.shared.domain.PageRequest;
import java.util.List;
import java.util.function.Function;

/** One page of a collection; {@code lastPage} is 1 when the collection is empty. */
public record PageResponse<T>(List<T> data, int page, int size, long total, long lastPage) {

    public static <D, T> PageResponse<T> of(Page<D> page, PageRequest request, Function<D, T> view) {
        long lastPage = Math.max(1, Math.ceilDiv(page.total(), (long) request.size()));
        return new PageResponse<>(page.items().stream().map(view).toList(), request.page(), request.size(),
                page.total(), lastPage);
    }
}
