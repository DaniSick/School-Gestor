package dev.ledgerflow.core.poliza.domain;

import dev.ledgerflow.core.shared.domain.Movement;
import java.time.LocalDate;
import java.util.List;
import java.util.function.ToLongFunction;

/** Content of a journal entry. */
public record PolizaData(Long tipoPolizaId, String descripcion, LocalDate fecha, List<Linea> lineas) {

    public static final int MIN_LINES = 2;
    public static final int MAX_LINES = 500;

    /** Debit ({@code cargo}) or credit ({@code abono}) of one account, in cents. */
    public record Linea(Long cuentaId, String descripcion, Long cargo, Long abono) {
    }

    public long totalCargos() {
        return total(Linea::cargo);
    }

    public long totalAbonos() {
        return total(Linea::abono);
    }

    public List<Movement> movements() {
        return lineas.stream().map(l -> new Movement(l.cuentaId(), l.cargo(), l.abono())).toList();
    }

    private long total(ToLongFunction<Linea> amount) {
        return lineas.stream().mapToLong(amount).reduce(0, Math::addExact);
    }
}
