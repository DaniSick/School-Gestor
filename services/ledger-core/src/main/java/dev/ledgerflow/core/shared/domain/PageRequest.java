package dev.ledgerflow.core.shared.domain;

/** 1-based page selection. */
public record PageRequest(int page, int size) {

    public static final int MAX_SIZE = 100;

    public PageRequest {
        ValidationErrors errors = new ValidationErrors();
        if (page < 1) {
            errors.add("page", "La página debe ser mayor o igual a 1.");
        }
        if (size < 1 || size > MAX_SIZE) {
            errors.add("size", "El tamaño de página debe estar entre 1 y " + MAX_SIZE + ".");
        }
        errors.throwIfAny();
    }

    public long offset() {
        return (page - 1L) * size;
    }
}
