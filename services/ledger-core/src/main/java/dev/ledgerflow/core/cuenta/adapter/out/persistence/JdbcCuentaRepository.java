package dev.ledgerflow.core.cuenta.adapter.out.persistence;

import dev.ledgerflow.core.cuenta.application.port.out.CuentaRepository;
import dev.ledgerflow.core.cuenta.domain.Cuenta;
import dev.ledgerflow.core.cuenta.domain.CuentaData;
import dev.ledgerflow.core.cuenta.domain.CuentaOption;
import dev.ledgerflow.core.cuenta.domain.TipoCuenta;
import dev.ledgerflow.core.shared.adapter.out.persistence.Timestamps;
import dev.ledgerflow.core.shared.domain.Money;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
class JdbcCuentaRepository implements CuentaRepository {

    private static final String SELECT = """
            SELECT id, parent_id, numero, nombre, tipo, cargo, haber
            FROM cuentas
            WHERE empresa_id = :empresaId
            """;

    private static final String INSERT = """
            INSERT INTO cuentas (empresa_id, parent_id, numero, nombre, tipo, created_at, updated_at)
            VALUES (:empresaId, :parentId, :numero, :nombre, :tipo, :now, :now)
            """;

    private static final String UPDATE = """
            UPDATE cuentas
            SET parent_id = :parentId, numero = :numero, nombre = :nombre, tipo = :tipo, updated_at = :now
            WHERE id = :id AND empresa_id = :empresaId
            """;

    private final JdbcClient jdbc;

    JdbcCuentaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Cuenta> list(long empresaId) {
        return jdbc.sql(SELECT + "ORDER BY numero, id").param("empresaId", empresaId).query(JdbcCuentaRepository::map).list();
    }

    @Override
    public List<CuentaOption> options(long empresaId, TipoCuenta tipo, Long excludeId) {
        String sql = "SELECT id, numero, nombre FROM cuentas WHERE empresa_id = :empresaId AND id <> :excludeId"
                + (tipo == null ? "" : " AND tipo = :tipo") + " ORDER BY numero, id";
        JdbcClient.StatementSpec spec = jdbc.sql(sql)
                .param("empresaId", empresaId)
                .param("excludeId", excludeId == null ? 0L : excludeId);
        return (tipo == null ? spec : spec.param("tipo", tipo.value()))
                .query((rs, n) -> new CuentaOption(rs.getLong("id"), rs.getString("numero"), rs.getString("nombre")))
                .list();
    }

    @Override
    public Optional<Cuenta> find(long empresaId, long id) {
        return jdbc.sql(SELECT + "AND id = :id").param("empresaId", empresaId).param("id", id)
                .query(JdbcCuentaRepository::map).optional();
    }

    @Override
    public boolean numeroTaken(long empresaId, String numero, Long exceptId) {
        return jdbc.sql("SELECT COUNT(*) FROM cuentas WHERE empresa_id = :empresaId AND numero = :numero AND id <> :exceptId")
                .param("empresaId", empresaId)
                .param("numero", numero)
                .param("exceptId", exceptId == null ? 0L : exceptId)
                .query(Long.class).single() > 0;
    }

    @Override
    public boolean anyWithMovements(Collection<Long> ids) {
        return jdbc.sql("SELECT id FROM lineas_polizas WHERE cuenta_id IN (:ids) LIMIT 1")
                .param("ids", ids).query(Long.class).optional().isPresent();
    }

    @Override
    public Set<Long> detailAccounts(long empresaId, Collection<Long> ids) {
        if (ids.isEmpty()) {
            return Set.of();
        }
        return Set.copyOf(jdbc.sql("SELECT id FROM cuentas WHERE empresa_id = :empresaId AND tipo = 'detalle' AND id IN (:ids)")
                .param("empresaId", empresaId).param("ids", ids).query(Long.class).list());
    }

    @Override
    public long insert(long empresaId, CuentaData data) {
        GeneratedKeyHolder key = new GeneratedKeyHolder();
        bind(jdbc.sql(INSERT), empresaId, data).update(key, "id");
        return key.getKeyAs(Number.class).longValue();
    }

    @Override
    public void update(long empresaId, long id, CuentaData data) {
        bind(jdbc.sql(UPDATE), empresaId, data).param("id", id).update();
    }

    @Override
    public void delete(long empresaId, long id) {
        jdbc.sql("DELETE FROM cuentas WHERE id = :id AND empresa_id = :empresaId")
                .param("id", id).param("empresaId", empresaId).update();
    }

    private static JdbcClient.StatementSpec bind(JdbcClient.StatementSpec sql, long empresaId, CuentaData data) {
        return sql.param("empresaId", empresaId)
                .param("parentId", data.parentId(), Types.BIGINT)
                .param("numero", data.numero())
                .param("nombre", data.nombre())
                .param("tipo", data.tipo().value())
                .param("now", Timestamps.now());
    }

    private static Cuenta map(ResultSet rs, int row) throws SQLException {
        CuentaData data = new CuentaData(rs.getObject("parent_id", Long.class), rs.getString("numero"),
                rs.getString("nombre"), TipoCuenta.from(rs.getString("tipo")).orElseThrow());
        return new Cuenta(rs.getLong("id"), data,
                Money.toCents(rs.getBigDecimal("cargo")), Money.toCents(rs.getBigDecimal("haber")));
    }
}
