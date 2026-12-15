package dev.ledgerflow.core.shared.domain;

/** Valid request refused by a business rule. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
