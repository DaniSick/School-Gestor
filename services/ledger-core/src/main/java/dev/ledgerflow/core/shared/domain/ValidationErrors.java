package dev.ledgerflow.core.shared.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Collects messages keyed by Laravel-style dot paths, e.g. {@code lineas.0.cargo}. */
public final class ValidationErrors {

    private final Map<String, List<String>> fields = new LinkedHashMap<>();

    public void add(String path, String message) {
        fields.computeIfAbsent(path, k -> new ArrayList<>()).add(message);
    }

    public boolean isEmpty() {
        return fields.isEmpty();
    }

    public Map<String, List<String>> fields() {
        return fields;
    }

    public void throwIfAny() {
        if (!isEmpty()) {
            throw new ValidationException(fields);
        }
    }
}
