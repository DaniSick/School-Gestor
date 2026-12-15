package dev.ledgerflow.core.cuenta.application.port.in;

import dev.ledgerflow.core.cuenta.domain.Cuenta;
import dev.ledgerflow.core.cuenta.domain.CuentaOption;
import dev.ledgerflow.core.cuenta.domain.TipoCuenta;
import dev.ledgerflow.core.shared.domain.Submission;
import java.util.List;

public interface ManageCuentas {

    /** Whole chart ordered by numero. */
    List<Cuenta> list(long empresaId);

    /**
     * @param tipo      null for every type
     * @param excludeId account to leave out, or null
     */
    List<CuentaOption> options(long empresaId, TipoCuenta tipo, Long excludeId);

    Cuenta get(long empresaId, long id);

    Cuenta create(long empresaId, Submission<CuentaCommand> submission);

    /** Re-parenting moves the balance of the branch between its old and new ancestors. */
    Cuenta update(long empresaId, long id, Submission<CuentaCommand> submission);

    /** Deletes the account and its sub-accounts; refused when any of them has movements. */
    void delete(long empresaId, long id);
}
