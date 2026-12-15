package dev.ledgerflow.core.balance.domain;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ledgerflow.core.shared.domain.AccountHierarchy;
import dev.ledgerflow.core.shared.domain.Movement;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BalanceRollupTest {

    /** 1 > 2 > 3, 1 > 4, and 5 on its own. */
    private static AccountHierarchy tree() {
        Map<Long, Long> parents = new HashMap<>();
        parents.put(1L, null);
        parents.put(2L, 1L);
        parents.put(3L, 2L);
        parents.put(4L, 1L);
        parents.put(5L, null);
        return new AccountHierarchy(parents);
    }

    @Test
    void rollsMovementsUpToEveryAncestor() {
        BalanceRollup rollup = new BalanceRollup(tree())
                .add(new Movement(3, 150, 0))
                .add(new Movement(4, 0, 100));
        assertThat(rollup.changes()).containsExactly(
                new Movement(1, 150, 100), new Movement(2, 150, 0), new Movement(3, 150, 0), new Movement(4, 0, 100));
        assertThat(rollup.totals()).hasSize(5).contains(new Movement(5, 0, 0));
    }

    @Test
    void reversalCancelsOutAndUntouchedAncestorsAreNotUpdated() {
        // Moving 100 from account 3 to 4 changes both branches but not their common ancestor.
        BalanceRollup rollup = new BalanceRollup(tree())
                .add(new Movement(3, 100, 0).reversed())
                .add(new Movement(4, 100, 0));
        assertThat(rollup.changes()).containsExactly(
                new Movement(2, -100, 0), new Movement(3, -100, 0), new Movement(4, 100, 0));
    }
}
