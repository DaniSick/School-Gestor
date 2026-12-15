package dev.ledgerflow.core.shared.domain;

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
}
