package dev.ledgerflow.core.poliza.domain;

import java.util.List;

/** Posted journal entry with its lines in posting order; amounts in cents. */
public record Poliza(PolizaHeader header, List<Linea> lineas) {

    public record Linea(long id, String descripcion, long cargo, long abono, Cuenta cuenta) {
    }

    public record Cuenta(long id, String numero, String nombre) {
    }
}
