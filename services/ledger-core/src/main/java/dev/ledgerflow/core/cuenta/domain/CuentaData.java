package dev.ledgerflow.core.cuenta.domain;

/** Attributes a user decides of an account. {@code parentId} is null for a root account. */
public record CuentaData(Long parentId, String numero, String nombre, TipoCuenta tipo) {
}
