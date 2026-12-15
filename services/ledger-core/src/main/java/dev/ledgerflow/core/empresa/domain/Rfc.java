package dev.ledgerflow.core.empresa.domain;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** Mexican tax id in upper case: 12 characters (legal entity) or 13 (individual). */
public record Rfc(String value) {

    private static final Pattern FORMAT = Pattern.compile("[A-ZÑ&]{3,4}\\d{6}[A-Z0-9]{2,3}");

    /** Normalizes to upper case; empty when the format is not valid. */
    public static Optional<Rfc> parse(String text) {
        String value = text.strip().toUpperCase(Locale.ROOT);
        return FORMAT.matcher(value).matches() ? Optional.of(new Rfc(value)) : Optional.empty();
    }
}
