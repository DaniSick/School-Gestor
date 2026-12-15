package dev.ledgerflow.core.shared.domain;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Parent/child relations of one empresa's accounts. Tolerates cycles in corrupt data. Shared by cuenta and balance. */
public final class AccountHierarchy {

    private final Map<Long, Long> parents;

    /** @param parents account id to parent id (null for roots) */
    public AccountHierarchy(Map<Long, Long> parents) {
        this.parents = parents;
    }

    public Collection<Long> ids() {
        return parents.keySet();
    }

    /** The account followed by its ancestors up to the root. */
    public Set<Long> pathToRoot(long cuentaId) {
        Set<Long> path = new LinkedHashSet<>();
        for (Long id = cuentaId; id != null && path.add(id); id = parents.get(id)) {
            // add() stops the walk on a repeated account
        }
        return path;
    }

    /** The account and every account below it. */
    public Set<Long> branch(long cuentaId) {
        Map<Long, List<Long>> children = new HashMap<>();
        parents.forEach((id, parent) -> children.computeIfAbsent(parent, k -> new ArrayList<>()).add(id));
        Set<Long> branch = new LinkedHashSet<>();
        Deque<Long> pending = new ArrayDeque<>(List.of(cuentaId));
        while (!pending.isEmpty()) {
            Long id = pending.remove();
            if (branch.add(id)) {
                pending.addAll(children.getOrDefault(id, List.of()));
            }
        }
        return branch;
    }

    public boolean hasChildren(long cuentaId) {
        return parents.containsValue(cuentaId);
    }

    /** Whether hanging the account from {@code parentId} would make it its own ancestor. */
    public boolean wouldCreateCycle(long cuentaId, long parentId) {
        return branch(cuentaId).contains(parentId);
    }
}
