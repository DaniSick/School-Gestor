package dev.ledgerflow.core.report;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

public record BalanzaReport(Empresa empresa, LocalDate desde, LocalDate hasta, List<Cuenta> cuentas, Totales totales) {

    @Schema(name = "BalanzaCuenta")
    public record Cuenta(long id, String numero, String nombre, String cargosPeriodo, String abonosPeriodo, String saldo) {
    }

    @Schema(name = "BalanzaTotales")
    public record Totales(String cargosPeriodo, String abonosPeriodo, String saldo) {
    }
}
