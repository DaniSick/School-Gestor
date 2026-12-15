package dev.ledgerflow.core.support;

/** Valid request refused by a business rule: 409 {@code conflict}. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
