package dev.ledgerflow.core.shared.domain;

/** Amounts in cents posted to one account. */
public record Movement(long cuentaId, long cargo, long haber) {

    public Movement reversed() {
        return new Movement(cuentaId, -cargo, -haber);
    }
}
