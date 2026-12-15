package dev.ledgerflow.core.shared.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Rejected input, with messages by field. */
public class ValidationException extends RuntimeException {

    private final transient Map<String, List<String>> fields;

    public ValidationException(Map<String, List<String>> fields) {
        super("Los datos proporcionados no son válidos.");
        this.fields = Collections.unmodifiableMap(new LinkedHashMap<>(fields));
    }

    public static ValidationException of(String field, String message) {
        return new ValidationException(Map.of(field, List.of(message)));
    }

    public Map<String, List<String>> fields() {
        return fields;
    }
}
