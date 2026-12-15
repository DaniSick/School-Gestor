package dev.ledgerflow.core.support;

/** Missing record, or a record of another empresa: 404 {@code not_found}. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
