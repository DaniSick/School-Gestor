package dev.ledgerflow.core.poliza.domain;

import java.time.LocalDate;

/** Posted journal entry without its lines; totals in cents. */
public record PolizaHeader(long id, LocalDate fecha, String descripcion, long totalCargos, long totalAbonos,
                           boolean finalizado, Tipo tipo) {

    public record Tipo(long id, String tipo, String descripcion) {
    }
}
