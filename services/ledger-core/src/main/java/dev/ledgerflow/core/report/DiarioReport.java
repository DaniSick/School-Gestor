package dev.ledgerflow.core.report;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

public record DiarioReport(Empresa empresa, LocalDate desde, LocalDate hasta, List<Poliza> polizas, Totales totales) {

    @Schema(name = "DiarioPoliza")
    public record Poliza(long id, LocalDate fecha, String tipo,
                         @Schema(types = {"string", "null"}) String tipoDescripcion, String descripcion,
                         String totalCargos, String totalAbonos, List<Linea> lineas) {
    }

    @Schema(name = "DiarioLinea")
    public record Linea(String cuentaNumero, String cuentaNombre,
                        @Schema(types = {"string", "null"}) String descripcion, String cargo, String abono) {
    }

    @Schema(name = "DiarioTotales")
    public record Totales(String cargos, String abonos) {
    }
}
