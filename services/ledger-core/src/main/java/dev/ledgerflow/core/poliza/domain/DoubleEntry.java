package dev.ledgerflow.core.poliza.domain;

import dev.ledgerflow.core.shared.domain.Money;
import dev.ledgerflow.core.shared.domain.ValidationErrors;

/** Double-entry rules over an entry whose values are all present, compared in integer cents. */
public final class DoubleEntry {

    private static final long MAX_TOTAL = Money.toCents(Money.MAX);

    private DoubleEntry() {
    }

    public static void check(PolizaData poliza, ValidationErrors errors) {
        for (int i = 0; i < poliza.lineas().size(); i++) {
            PolizaData.Linea linea = poliza.lineas().get(i);
            // Each line is either a debit or a credit, never both or neither.
            if ((linea.cargo() > 0) == (linea.abono() > 0)) {
                errors.add("lineas." + i + ".cargo", "Cada línea debe tener cargo o abono, no ambos.");
            }
        }
        long cargos = poliza.totalCargos();
        if (cargos != poliza.totalAbonos()) {
            errors.add("lineas", "Los totales de cargos y abonos deben ser iguales.");
        } else if (cargos > MAX_TOTAL) {
            errors.add("lineas", "El total de la póliza no debe ser mayor que " + Money.MAX.toPlainString() + ".");
        }
    }
}
