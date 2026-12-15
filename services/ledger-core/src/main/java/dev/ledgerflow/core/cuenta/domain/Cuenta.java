package dev.ledgerflow.core.cuenta.domain;

/** Entry of the chart of accounts with its balance in cents, which includes all its descendants. */
public record Cuenta(long id, CuentaData data, long cargo, long haber) {
}
