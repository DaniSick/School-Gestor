package dev.ledgerflow.core.poliza;

import dev.ledgerflow.core.balance.Movement;

/** One journal line; amounts in cents. */
record LineaData(long cuentaId, String descripcion, long cargo, long abono) {

    Movement movement() {
        return new Movement(cuentaId, cargo, abono);
    }
}
