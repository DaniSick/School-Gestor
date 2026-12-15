package dev.ledgerflow.core.balance.domain;

import dev.ledgerflow.core.shared.domain.AccountHierarchy;
import dev.ledgerflow.core.shared.domain.Movement;
import java.util.ArrayList;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;

/** Accumulates movements on their account and every ancestor. */
public final class BalanceRollup {

    private final AccountHierarchy hierarchy;
    // Sorted so accounts are always updated (and locked) in the same order.
    private final SortedMap<Long, long[]> amounts = new TreeMap<>();

    public BalanceRollup(AccountHierarchy hierarchy) {
        this.hierarchy = hierarchy;
    }

    public BalanceRollup add(Movement movement) {
        for (long id : hierarchy.pathToRoot(movement.cuentaId())) {
            long[] amount = amounts.computeIfAbsent(id, k -> new long[2]);
            amount[0] = Math.addExact(amount[0], movement.cargo());
            amount[1] = Math.addExact(amount[1], movement.haber());
        }
        return this;
    }

    /** One entry per touched account whose balance actually changes. */
    public List<Movement> changes() {
        List<Movement> changes = new ArrayList<>();
        amounts.forEach((id, amount) -> {
            if (amount[0] != 0 || amount[1] != 0) {
                changes.add(new Movement(id, amount[0], amount[1]));
            }
        });
        return changes;
    }

    /** One entry per account of the hierarchy, zero for those without movements. */
    public List<Movement> totals() {
        return hierarchy.ids().stream().sorted()
                .map(id -> {
                    long[] amount = amounts.getOrDefault(id, new long[2]);
                    return new Movement(id, amount[0], amount[1]);
                })
                .toList();
    }
}
