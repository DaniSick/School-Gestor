package dev.ledgerflow.reports.report;

import java.time.LocalDate;
import java.util.List;

public record BalanzaReport(Empresa empresa, LocalDate desde, LocalDate hasta, List<Cuenta> cuentas, Totales totales) {

    public record Cuenta(long id, String numero, String nombre, String cargosPeriodo, String abonosPeriodo, String saldo) {
    }

    public record Totales(String cargosPeriodo, String abonosPeriodo, String saldo) {
    }
}
