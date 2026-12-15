package dev.ledgerflow.core.shared.domain;

/** Unacceptable parameter that is not a form field, identified by a stable code. */
public class InvalidInputException extends RuntimeException {

    private final String code;

    public InvalidInputException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
