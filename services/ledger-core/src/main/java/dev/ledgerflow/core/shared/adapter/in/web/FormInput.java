package dev.ledgerflow.core.shared.adapter.in.web;

import dev.ledgerflow.core.shared.domain.Money;
import dev.ledgerflow.core.shared.domain.Submission;
import dev.ledgerflow.core.shared.domain.ValidationErrors;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Reads a JSON object with the semantics of Laravel's form validation, so every problem of a request is reported at
 * once under the field name the form uses: strings are trimmed, blank means absent, and numbers may be sent as strings.
 * Each reader records at most one message per field and returns {@code null} when the value is missing or invalid.
 */
public final class FormInput {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);
    private static final Pattern INTEGER = Pattern.compile("[+-]?\\d{1,18}");
    private static final Pattern DECIMAL = Pattern.compile("[+-]?(\\d{1,30}(\\.\\d{0,30})?|\\.\\d{1,30})");
    private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+");

    private static final Map<String, String> LABELS = Map.ofEntries(
            Map.entry("razon_social", "razón social"),
            Map.entry("rfc", "RFC"),
            Map.entry("direccion", "dirección"),
            Map.entry("telefono", "teléfono"),
            Map.entry("email", "correo electrónico"),
            Map.entry("representante_legal", "representante legal"),
            Map.entry("fecha_creacion", "fecha de creación"),
            Map.entry("numero", "número"),
            Map.entry("parent_id", "cuenta padre"),
            Map.entry("tipo_poliza_id", "tipo de póliza"),
            Map.entry("descripcion", "descripción"),
            Map.entry("lineas", "líneas"),
            Map.entry("cuenta_id", "cuenta"));

    private final Map<?, ?> values;
    private final String prefix;
    private final ValidationErrors errors;

    private FormInput(Map<?, ?> values, String prefix, ValidationErrors errors) {
        this.values = values;
        this.prefix = prefix;
        this.errors = errors;
    }

    public static FormInput of(Map<String, ?> body) {
        return new FormInput(body == null ? Map.of() : body, "", new ValidationErrors());
    }

    public ValidationErrors errors() {
        return errors;
    }

    /** The values read from this input, together with the problems found. */
    public <T> Submission<T> submit(T data) {
        return new Submission<>(data, errors);
    }

    private String path(String field) {
        return prefix + field;
    }

    public boolean has(String field) {
        return values.containsKey(field);
    }

    /** Absent, null or blank. */
    public boolean missing(String field) {
        return value(field) == null;
    }

    public String requiredString(String field, int max) {
        Object value = required(field);
        return value == null ? null : string(field, value, max);
    }

    public String optionalString(String field, int max) {
        Object value = value(field);
        return value == null ? null : string(field, value, max);
    }

    public String requiredEmail(String field, int max) {
        String value = requiredString(field, max);
        if (value != null && !EMAIL.matcher(value).matches()) {
            return reject(field, "El campo %s debe ser un correo electrónico válido.");
        }
        return value;
    }

    public Long requiredId(String field) {
        Object value = required(field);
        return value == null ? null : integer(field, value);
    }

    public Long optionalId(String field) {
        Object value = value(field);
        return value == null ? null : integer(field, value);
    }

    public LocalDate requiredDate(String field) {
        Object value = required(field);
        if (value == null) {
            return null;
        }
        try {
            if (value instanceof String text) {
                return LocalDate.parse(text, DATE);
            }
        } catch (DateTimeParseException e) {
            // reported below
        }
        return reject(field, "El campo %s debe ser una fecha válida (AAAA-MM-DD).");
    }

    public Boolean optionalBoolean(String field) {
        if (!has(field)) {
            return null;
        }
        return switch (String.valueOf(value(field))) {
            case "true", "1" -> Boolean.TRUE;
            case "false", "0" -> Boolean.FALSE;
            default -> reject(field, "El campo %s debe ser verdadero o falso.");
        };
    }

    /** Non-negative amount that fits a {@code decimal(15,2)} column, in cents. */
    public Long requiredCents(String field) {
        Object value = required(field);
        if (value == null) {
            return null;
        }
        BigDecimal amount;
        if (value instanceof Number number) {
            amount = new BigDecimal(number.toString()).stripTrailingZeros();
        } else if (value instanceof String text && DECIMAL.matcher(text).matches()) {
            amount = new BigDecimal(text);
        } else {
            return reject(field, "El campo %s debe ser un número.");
        }
        if (amount.scale() > 2) {
            return reject(field, "El campo %s debe tener como máximo 2 decimales.");
        }
        if (amount.signum() < 0) {
            return reject(field, "El campo %s no puede ser negativo.");
        }
        if (amount.compareTo(Money.MAX) > 0) {
            return reject(field, "El campo %s no debe ser mayor que " + Money.MAX.toPlainString() + ".");
        }
        return Money.toCents(amount);
    }

    /** Objects of a list; elements that are not objects read as empty ones. Not read when the size is out of range. */
    public List<FormInput> requiredList(String field, int min, int max, String tooFewMessage) {
        Object value = required(field);
        if (value == null) {
            return List.of();
        }
        if (!(value instanceof List<?> list)) {
            reject(field, "El campo %s debe ser una lista.");
            return List.of();
        }
        if (list.isEmpty()) {
            reject(field, "El campo %s es obligatorio.");
            return List.of();
        }
        if (list.size() > max) {
            reject(field, "El campo %s no debe tener más de " + max + " elementos.");
            return List.of();
        }
        if (list.size() < min) {
            reject(field, tooFewMessage);
        }
        List<FormInput> items = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            Map<?, ?> item = list.get(i) instanceof Map<?, ?> map ? map : Map.of();
            items.add(new FormInput(item, path(field) + "." + i + ".", errors));
        }
        return items;
    }

    /** Records a message for a field ({@code %s} is its Spanish label) and returns null for convenience. */
    public <T> T reject(String field, String message) {
        errors.add(path(field), message.replace("%s", LABELS.getOrDefault(field, field)));
        return null;
    }

    private Object required(String field) {
        Object value = value(field);
        return value == null ? reject(field, "El campo %s es obligatorio.") : value;
    }

    private Object value(String field) {
        Object value = values.get(field);
        if (value instanceof String text) {
            String stripped = text.strip();
            return stripped.isEmpty() ? null : stripped;
        }
        return value;
    }

    private String string(String field, Object value, int max) {
        // PostgreSQL cannot store NUL characters.
        if (!(value instanceof String text) || text.indexOf('\0') >= 0) {
            return reject(field, "El campo %s debe ser una cadena de texto.");
        }
        if (text.codePointCount(0, text.length()) > max) {
            return reject(field, "El campo %s no debe tener más de " + max + " caracteres.");
        }
        return text;
    }

    private Long integer(String field, Object value) {
        if (value instanceof Integer || value instanceof Long) {
            return ((Number) value).longValue();
        }
        if (value instanceof String text && INTEGER.matcher(text).matches()) {
            return Long.valueOf(text);
        }
        return reject(field, "El campo %s debe ser un número entero.");
    }
}
