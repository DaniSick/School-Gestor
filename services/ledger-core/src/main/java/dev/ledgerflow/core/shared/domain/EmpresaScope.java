package dev.ledgerflow.core.shared.domain;

import java.util.Collection;
import java.util.Set;

/**
 * The empresas a listing may include. The caller decides who may see what; naming no empresa at all means an empty
 * result, never everything.
 */
public record EmpresaScope(boolean all, Set<Long> ids) {

    private static final EmpresaScope EVERY = new EmpresaScope(true, Set.of());

    public EmpresaScope {
        ids = Set.copyOf(ids);
    }

    public static EmpresaScope every() {
        return EVERY;
    }

    /** @param ids null for every empresa */
    public static EmpresaScope ofNullable(Collection<Long> ids) {
        return ids == null ? EVERY : new EmpresaScope(false, Set.copyOf(ids));
    }

    public boolean includes(long empresaId) {
        return all || ids.contains(empresaId);
    }
}
