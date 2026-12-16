package dev.ledgerflow.core.shared.adapter.out.persistence;

import dev.ledgerflow.core.shared.domain.EmpresaScope;

/** SQL condition of an {@link EmpresaScope}. Bind {@code scope.ids()} to {@link #PARAM} in the same statement. */
public final class ScopeSql {

    public static final String PARAM = "scopeIds";

    private ScopeSql() {
    }

    /** @param column trusted column name, never user input */
    public static String condition(EmpresaScope scope, String column) {
        if (scope.all()) {
            return "1 = 1";
        }
        return scope.ids().isEmpty() ? "1 = 0" : column + " IN (:" + PARAM + ")";
    }
}
