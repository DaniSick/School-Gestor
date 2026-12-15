package dev.ledgerflow.core.balance;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AccountHierarchyTest {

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
    void walksUpAndDown() {
        assertThat(tree().pathToRoot(3)).containsExactly(3L, 2L, 1L);
        assertThat(tree().branch(1)).containsExactlyInAnyOrder(1L, 2L, 3L, 4L);
        assertThat(tree().branch(5)).containsExactly(5L);
        assertThat(tree().hasChildren(2)).isTrue();
        assertThat(tree().hasChildren(3)).isFalse();
    }

    @Test
    void detectsCycles() {
        assertThat(tree().wouldCreateCycle(1, 1)).isTrue();
        assertThat(tree().wouldCreateCycle(1, 3)).isTrue();
        assertThat(tree().wouldCreateCycle(2, 4)).isFalse();
        assertThat(tree().wouldCreateCycle(3, 5)).isFalse();
    }

    @Test
    void corruptCyclesDoNotHang() {
        AccountHierarchy loop = new AccountHierarchy(Map.of(1L, 2L, 2L, 1L));
        assertThat(loop.pathToRoot(1)).containsExactly(1L, 2L);
        assertThat(loop.branch(1)).containsExactlyInAnyOrder(1L, 2L);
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
