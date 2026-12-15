package dev.ledgerflow.core.cuenta.application.port.in;

import dev.ledgerflow.core.cuenta.domain.CuentaData;

/** @param keepParent on update, keep the current parent because none was submitted */
public record CuentaCommand(CuentaData data, boolean keepParent) {
}
