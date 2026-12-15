package dev.ledgerflow.core.balance.application.port.in;

import dev.ledgerflow.core.shared.domain.Movement;
import java.util.Collection;

/**
 * Single owner of the denormalized balances of the accounts: each one holds the sum of its own movements plus those of
 * all its descendants.
 */
public interface AccountBalances {

    /** Adds movements to their accounts and every ancestor. The caller already holds the lock of the empresa. */
    void apply(long empresaId, Collection<Movement> movements);

    /** Rebuilds every balance of the empresa from its finalized journal entries. */
    void rebuild(long empresaId);
}
