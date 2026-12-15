package dev.ledgerflow.core.cuenta.application.port.out;

import dev.ledgerflow.core.cuenta.domain.Cuenta;
import dev.ledgerflow.core.cuenta.domain.CuentaData;
import dev.ledgerflow.core.cuenta.domain.CuentaOption;
import dev.ledgerflow.core.cuenta.domain.TipoCuenta;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface CuentaRepository {

    /** Ordered by numero. */
    List<Cuenta> list(long empresaId);

    /** Ordered by numero; {@code tipo} and {@code excludeId} may be null. */
    List<CuentaOption> options(long empresaId, TipoCuenta tipo, Long excludeId);

    Optional<Cuenta> find(long empresaId, long id);

    /** @param exceptId account to ignore, or null */
    boolean numeroTaken(long empresaId, String numero, Long exceptId);

    boolean anyWithMovements(Collection<Long> ids);

    /** Subset of the ids that are detail accounts of the empresa. */
    Set<Long> detailAccounts(long empresaId, Collection<Long> ids);

    /** Returns the new id; the balance starts at zero. */
    long insert(long empresaId, CuentaData data);

    /** Does not touch the balance. */
    void update(long empresaId, long id, CuentaData data);

    /** Also deletes the sub-accounts. */
    void delete(long empresaId, long id);
}
