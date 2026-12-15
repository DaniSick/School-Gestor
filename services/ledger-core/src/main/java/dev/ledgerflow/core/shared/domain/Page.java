package dev.ledgerflow.core.shared.domain;

import java.util.List;

/** Items of the requested page and the size of the whole collection. */
public record Page<T>(List<T> items, long total) {
}
