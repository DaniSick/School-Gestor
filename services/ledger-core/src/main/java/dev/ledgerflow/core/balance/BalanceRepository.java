package dev.ledgerflow.core.balance;

import dev.ledgerflow.core.support.Money;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class BalanceRepository {

    private static final String TOTALS = """
            SELECT l.cuenta_id, SUM(l.cargo) AS cargo, SUM(l.abono) AS abono
            FROM lineas_polizas l
            JOIN contenedores_polizas p ON p.id = l.contenedor_poliza_id
            WHERE p.empresa_id = :empresaId
              AND p.finalizado = TRUE
            GROUP BY l.cuenta_id
            """;

    private final JdbcClient jdbc;
    private final JdbcTemplate template;

    public BalanceRepository(JdbcClient jdbc, JdbcTemplate template) {
        this.jdbc = jdbc;
        this.template = template;
    }

    public AccountHierarchy hierarchy(long empresaId) {
        Map<Long, Long> parents = new HashMap<>();
        jdbc.sql("SELECT id, parent_id FROM cuentas WHERE empresa_id = :empresaId")
                .param("empresaId", empresaId)
                .query(rs -> {
                    long parentId = rs.getLong("parent_id");
                    parents.put(rs.getLong("id"), rs.wasNull() ? null : parentId);
                });
        return new AccountHierarchy(parents);
    }

    /** Movements of finalized pólizas, aggregated per account. */
    public List<Movement> totals(long empresaId) {
        return jdbc.sql(TOTALS)
                .param("empresaId", empresaId)
                .query((rs, n) -> new Movement(rs.getLong("cuenta_id"),
                        Money.toCents(rs.getBigDecimal("cargo")), Money.toCents(rs.getBigDecimal("abono"))))
                .list();
    }

    public void increment(List<Movement> changes) {
        batch("UPDATE cuentas SET cargo = cargo + ?, haber = haber + ? WHERE id = ?", changes);
    }

    public void replace(List<Movement> balances) {
        batch("UPDATE cuentas SET cargo = ?, haber = ? WHERE id = ?", balances);
    }

    private void batch(String sql, List<Movement> movements) {
        template.batchUpdate(sql, movements.stream()
                .map(m -> new Object[] {Money.fromCents(m.cargo()), Money.fromCents(m.haber()), m.cuentaId()})
                .toList());
    }
}
