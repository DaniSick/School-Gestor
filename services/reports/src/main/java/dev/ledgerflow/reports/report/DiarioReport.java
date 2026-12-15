package dev.ledgerflow.reports.report;

import java.time.LocalDate;
import java.util.List;

public record DiarioReport(Empresa empresa, LocalDate desde, LocalDate hasta, List<Poliza> polizas, Totales totales) {

    public record Poliza(long id, LocalDate fecha, String tipo, String tipoDescripcion, String descripcion,
                         String totalCargos, String totalAbonos, List<Linea> lineas) {
    }

    public record Linea(String cuentaNumero, String cuentaNombre, String descripcion, String cargo, String abono) {
    }

    public record Totales(String cargos, String abonos) {
    }
}
