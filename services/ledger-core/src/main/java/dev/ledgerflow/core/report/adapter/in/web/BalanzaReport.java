package dev.ledgerflow.core.report.adapter.in.web;

import dev.ledgerflow.core.report.domain.Balanza;
import dev.ledgerflow.core.report.domain.ReportEmpresa;
import dev.ledgerflow.core.shared.domain.Money;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

public record BalanzaReport(ReportEmpresa empresa, LocalDate desde, LocalDate hasta, List<Cuenta> cuentas, Totales totales) {

    @Schema(name = "BalanzaCuenta")
    public record Cuenta(long id, String numero, String nombre, String cargosPeriodo, String abonosPeriodo, String saldo) {
    }

    @Schema(name = "BalanzaTotales")
    public record Totales(String cargosPeriodo, String abonosPeriodo, String saldo) {
    }

    static BalanzaReport of(Balanza b) {
        return new BalanzaReport(b.empresa(), b.periodo().desde(), b.periodo().hasta(),
                b.cuentas().stream()
                        .map(c -> new Cuenta(c.id(), c.numero(), c.nombre(), Money.format(c.cargosPeriodo()),
                                Money.format(c.abonosPeriodo()), Money.format(c.saldo())))
                        .toList(),
                new Totales(Money.format(b.totalCargos()), Money.format(b.totalAbonos()), Money.format(b.totalSaldo())));
    }
}
