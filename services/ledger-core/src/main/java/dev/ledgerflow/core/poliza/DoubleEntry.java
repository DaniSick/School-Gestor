package dev.ledgerflow.core.poliza;

import dev.ledgerflow.core.support.Money;
import dev.ledgerflow.core.support.ValidationErrors;
import java.util.List;

/** Double-entry rules over well-formed lines, compared in integer cents. */
final class DoubleEntry {

    private static final long MAX_TOTAL = Money.toCents(Money.MAX);

    private DoubleEntry() {
    }

    static void check(List<LineaData> lineas, ValidationErrors errors) {
        for (int i = 0; i < lineas.size(); i++) {
            LineaData linea = lineas.get(i);
            // Each line is either a debit or a credit, never both or neither.
            if ((linea.cargo() > 0) == (linea.abono() > 0)) {
                errors.add("lineas." + i + ".cargo", "Cada línea debe tener cargo o abono, no ambos.");
            }
        }
        long cargos = totalCargos(lineas);
        if (cargos != totalAbonos(lineas)) {
            errors.add("lineas", "Los totales de cargos y abonos deben ser iguales.");
        } else if (cargos > MAX_TOTAL) {
            errors.add("lineas", "El total de la póliza no debe ser mayor que " + Money.MAX.toPlainString() + ".");
        }
    }

    static long totalCargos(List<LineaData> lineas) {
        return lineas.stream().mapToLong(LineaData::cargo).reduce(0, Math::addExact);
    }

    static long totalAbonos(List<LineaData> lineas) {
        return lineas.stream().mapToLong(LineaData::abono).reduce(0, Math::addExact);
    }
}
