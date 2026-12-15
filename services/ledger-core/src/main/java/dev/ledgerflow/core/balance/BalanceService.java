package dev.ledgerflow.core.balance;

import java.util.Collection;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Single owner of the denormalized balances in cuentas.cargo / cuentas.haber: every account stores the sum of its own
 * movements plus those of all its descendants. Callers must hold the empresa lock, because {@link #recalculate}
 * overwrites what concurrent postings would add.
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class BalanceService {

    private final BalanceRepository repository;

    public BalanceService(BalanceRepository repository) {
        this.repository = repository;
    }

    /** Adds movements to their accounts and ancestors: one query for the hierarchy, one batched UPDATE per account. */
    public void apply(long empresaId, Collection<Movement> movements) {
        BalanceRollup rollup = new BalanceRollup(repository.hierarchy(empresaId));
        movements.forEach(rollup::add);
        repository.increment(rollup.changes());
    }

    /** Rebuilds every balance of the empresa from its finalized journal lines. */
    public void recalculate(long empresaId) {
        BalanceRollup rollup = new BalanceRollup(repository.hierarchy(empresaId));
        repository.totals(empresaId).forEach(rollup::add);
        repository.replace(rollup.totals());
    }
}
