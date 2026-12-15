package dev.ledgerflow.core.balance.application.port.out;

import dev.ledgerflow.core.shared.domain.AccountHierarchy;
import dev.ledgerflow.core.shared.domain.Movement;
import java.util.List;

public interface BalanceRepository {

    AccountHierarchy hierarchy(long empresaId);

    /** Movements of finalized journal entries, added up per account. */
    List<Movement> totals(long empresaId);

    void increment(List<Movement> changes);

    void replace(List<Movement> balances);
}
