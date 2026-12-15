package dev.ledgerflow.core.report.domain;

import dev.ledgerflow.core.shared.domain.InvalidInputException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Inclusive reporting period. Validated on construction. */
public record DateRange(LocalDate desde, LocalDate hasta) {

    /** Maximum number of calendar days (inclusive) a single report may span. */
    public static final int MAX_DAYS = 366;

    public DateRange {
        if (desde == null || hasta == null) {
            throw new InvalidInputException("invalid_range", "Los parámetros 'desde' y 'hasta' son obligatorios (YYYY-MM-DD)");
        }
        if (desde.getYear() < 1000 || hasta.getYear() > 9999) {
            throw new InvalidInputException("invalid_range", "El año debe estar entre 1000 y 9999");
        }
        if (desde.isAfter(hasta)) {
            throw new InvalidInputException("invalid_range", "'desde' no puede ser posterior a 'hasta'");
        }
        if (ChronoUnit.DAYS.between(desde, hasta) + 1 > MAX_DAYS) {
            throw new InvalidInputException("invalid_range", "El periodo no puede exceder " + MAX_DAYS + " días");
        }
    }
}
