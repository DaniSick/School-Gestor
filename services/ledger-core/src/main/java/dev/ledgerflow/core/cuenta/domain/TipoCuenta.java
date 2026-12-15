package dev.ledgerflow.core.cuenta.domain;

import java.util.Arrays;
import java.util.Optional;

public enum TipoCuenta {

    /** Summary account: groups sub-accounts and never receives movements. */
    ACUMULATIVA("acumulativa"),
    /** Detail account: the only kind that receives movements. */
    DETALLE("detalle");

    private final String value;

    TipoCuenta(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static Optional<TipoCuenta> from(String value) {
        return Arrays.stream(values()).filter(tipo -> tipo.value.equals(value)).findFirst();
    }
}
