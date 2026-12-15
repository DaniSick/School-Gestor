package dev.ledgerflow.core.report.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.Function;

/** Trial balance: movements of each detail account in a period and its balance at the end of it. */
public record Balanza(ReportEmpresa empresa, DateRange periodo, List<Cuenta> cuentas) {

    public record Cuenta(long id, String numero, String nombre,
                         BigDecimal cargosPeriodo, BigDecimal abonosPeriodo, BigDecimal saldo) {

        boolean conMovimientos() {
            return cargosPeriodo.signum() != 0 || abonosPeriodo.signum() != 0;
        }
    }

    public Balanza soloConMovimientos() {
        return new Balanza(empresa, periodo, cuentas.stream().filter(Cuenta::conMovimientos).toList());
    }

    public BigDecimal totalCargos() {
        return total(Cuenta::cargosPeriodo);
    }

    public BigDecimal totalAbonos() {
        return total(Cuenta::abonosPeriodo);
    }

    public BigDecimal totalSaldo() {
        return total(Cuenta::saldo);
    }

    private BigDecimal total(Function<Cuenta, BigDecimal> amount) {
        return cuentas.stream().map(amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
