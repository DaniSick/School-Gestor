package dev.ledgerflow.core.support;

import java.util.List;
import java.util.Map;

/** Rejected input: 400 {@code validation_failed}. */
public class ValidationException extends RuntimeException {

    private final transient Map<String, List<String>> fields;

    public ValidationException(Map<String, List<String>> fields) {
        super("Los datos proporcionados no son válidos.");
        this.fields = Map.copyOf(fields);
    }

    public static ValidationException of(String field, String message) {
        return new ValidationException(Map.of(field, List.of(message)));
    }

    public Map<String, List<String>> fields() {
        return fields;
    }
}
