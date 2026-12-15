package dev.ledgerflow.core.report.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;

/** General journal: finalized entries of a period in chronological order. */
public record Diario(ReportEmpresa empresa, DateRange periodo, List<Poliza> polizas) {

    public record Poliza(long id, LocalDate fecha, String tipo, String tipoDescripcion, String descripcion,
                         BigDecimal totalCargos, BigDecimal totalAbonos, List<Linea> lineas) {
    }

    public record Linea(String cuentaNumero, String cuentaNombre, String descripcion, BigDecimal cargo, BigDecimal abono) {
    }

    /** Sum of the listed lines, i.e. the actual movements. */
    public BigDecimal totalCargos() {
        return total(Linea::cargo);
    }

    /** Sum of the listed lines, i.e. the actual movements. */
    public BigDecimal totalAbonos() {
        return total(Linea::abono);
    }

    private BigDecimal total(Function<Linea, BigDecimal> amount) {
        return polizas.stream().flatMap(p -> p.lineas().stream()).map(amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
