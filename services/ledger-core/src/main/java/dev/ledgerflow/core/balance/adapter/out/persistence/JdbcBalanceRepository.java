package dev.ledgerflow.core.balance.adapter.out.persistence;

import dev.ledgerflow.core.balance.application.port.out.BalanceRepository;
import dev.ledgerflow.core.shared.domain.AccountHierarchy;
import dev.ledgerflow.core.shared.domain.Money;
import dev.ledgerflow.core.shared.domain.Movement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcBalanceRepository implements BalanceRepository {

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

    JdbcBalanceRepository(JdbcClient jdbc, JdbcTemplate template) {
        this.jdbc = jdbc;
        this.template = template;
    }

    @Override
    public AccountHierarchy hierarchy(long empresaId) {
        Map<Long, Long> parents = new HashMap<>();
        jdbc.sql("SELECT id, parent_id FROM cuentas WHERE empresa_id = :empresaId")
                .param("empresaId", empresaId)
                .query(rs -> {
                    parents.put(rs.getLong("id"), rs.getObject("parent_id", Long.class));
                });
        return new AccountHierarchy(parents);
    }

    @Override
    public List<Movement> totals(long empresaId) {
        return jdbc.sql(TOTALS)
                .param("empresaId", empresaId)
                .query((rs, n) -> new Movement(rs.getLong("cuenta_id"),
                        Money.toCents(rs.getBigDecimal("cargo")), Money.toCents(rs.getBigDecimal("abono"))))
                .list();
    }

    @Override
    public void increment(List<Movement> changes) {
        batch("UPDATE cuentas SET cargo = cargo + ?, haber = haber + ? WHERE id = ?", changes);
    }

    @Override
    public void replace(List<Movement> balances) {
        batch("UPDATE cuentas SET cargo = ?, haber = ? WHERE id = ?", balances);
    }

    private void batch(String sql, List<Movement> movements) {
        template.batchUpdate(sql, movements.stream()
                .map(m -> new Object[] {Money.fromCents(m.cargo()), Money.fromCents(m.haber()), m.cuentaId()})
                .toList());
    }
}
