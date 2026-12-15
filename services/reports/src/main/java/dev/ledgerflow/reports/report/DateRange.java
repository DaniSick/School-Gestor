package dev.ledgerflow.reports.report;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Inclusive reporting period. Validated on construction. */
public record DateRange(LocalDate desde, LocalDate hasta) {

    /** Maximum number of calendar days (inclusive) a single report may span. */
    public static final int MAX_DAYS = 366;

    public DateRange {
        if (desde == null || hasta == null) {
            throw new InvalidRangeException("Los parámetros 'desde' y 'hasta' son obligatorios (YYYY-MM-DD)");
        }
        if (desde.isAfter(hasta)) {
            throw new InvalidRangeException("'desde' no puede ser posterior a 'hasta'");
        }
        if (ChronoUnit.DAYS.between(desde, hasta) + 1 > MAX_DAYS) {
            throw new InvalidRangeException("El periodo no puede exceder " + MAX_DAYS + " días");
        }
    }
}
