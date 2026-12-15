package dev.ledgerflow.core.poliza;

import dev.ledgerflow.core.balance.Movement;
import dev.ledgerflow.core.cuenta.CuentaOption;
import dev.ledgerflow.core.support.Money;
import dev.ledgerflow.core.support.PageRequest;
import dev.ledgerflow.core.support.Timestamps;
import dev.ledgerflow.core.tipopoliza.TipoPolizaView;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class PolizaRepository {

    private static final String SELECT = """
            SELECT p.id, p.fecha, p.descripcion, p.total_cargos, p.total_abonos, p.finalizado,
                   t.id AS tipo_id, t.tipo, t.descripcion AS tipo_descripcion
            FROM contenedores_polizas p
            JOIN tipos_polizas t ON t.id = p.tipo_poliza_id
            WHERE p.empresa_id = :empresaId
            """;

    private static final String LINEAS = """
            SELECT l.id, l.descripcion, l.cargo, l.abono, c.id AS cuenta_id, c.numero, c.nombre
            FROM lineas_polizas l
            JOIN cuentas c ON c.id = l.cuenta_id
            WHERE l.contenedor_poliza_id = :polizaId
            ORDER BY l.id
            """;

    private static final String INSERT = """
            INSERT INTO contenedores_polizas (empresa_id, tipo_poliza_id, descripcion, fecha, total_cargos, total_abonos,
                                              finalizado, created_at, updated_at)
            VALUES (:empresaId, :tipoPolizaId, :descripcion, :fecha, :cargos, :abonos, TRUE, :now, :now)
            """;

    private static final String UPDATE = """
            UPDATE contenedores_polizas
            SET tipo_poliza_id = :tipoPolizaId, descripcion = :descripcion, fecha = :fecha,
                total_cargos = :cargos, total_abonos = :abonos, updated_at = :now
            WHERE id = :id AND empresa_id = :empresaId
            """;

    private static final String INSERT_LINEA = """
            INSERT INTO lineas_polizas (contenedor_poliza_id, cuenta_id, descripcion, cargo, abono, created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

    private final JdbcClient jdbc;
    private final JdbcTemplate template;

    public PolizaRepository(JdbcClient jdbc, JdbcTemplate template) {
        this.jdbc = jdbc;
        this.template = template;
    }

    List<PolizaSummary> page(long empresaId, PageRequest page) {
        return jdbc.sql(SELECT + "ORDER BY p.fecha DESC, p.id DESC LIMIT :size OFFSET :offset")
                .param("empresaId", empresaId)
                .param("size", page.size())
                .param("offset", page.offset())
                .query(PolizaRepository::map)
                .list();
    }

    long count(long empresaId) {
        return jdbc.sql("SELECT COUNT(*) FROM contenedores_polizas WHERE empresa_id = :empresaId")
                .param("empresaId", empresaId).query(Long.class).single();
    }

    Optional<PolizaSummary> find(long empresaId, long id) {
        return jdbc.sql(SELECT + "AND p.id = :id").param("empresaId", empresaId).param("id", id)
                .query(PolizaRepository::map).optional();
    }

    List<PolizaDetail.Linea> lineas(long polizaId) {
        return jdbc.sql(LINEAS).param("polizaId", polizaId)
                .query((rs, n) -> new PolizaDetail.Linea(rs.getLong("id"), rs.getString("descripcion"),
                        Money.format(rs.getBigDecimal("cargo")), Money.format(rs.getBigDecimal("abono")),
                        new CuentaOption(rs.getLong("cuenta_id"), rs.getString("numero"), rs.getString("nombre"))))
                .list();
    }

    /** Row lock held until the end of the transaction; false when the empresa has no such póliza. */
    boolean lock(long empresaId, long id) {
        return jdbc.sql("SELECT id FROM contenedores_polizas WHERE id = :id AND empresa_id = :empresaId FOR UPDATE")
                .param("id", id).param("empresaId", empresaId).query(Long.class).optional().isPresent();
    }

    List<Movement> movements(long polizaId) {
        return jdbc.sql("SELECT cuenta_id, cargo, abono FROM lineas_polizas WHERE contenedor_poliza_id = :polizaId")
                .param("polizaId", polizaId)
                .query((rs, n) -> new Movement(rs.getLong("cuenta_id"),
                        Money.toCents(rs.getBigDecimal("cargo")), Money.toCents(rs.getBigDecimal("abono"))))
                .list();
    }

    long insert(long empresaId, PolizaData data) {
        GeneratedKeyHolder key = new GeneratedKeyHolder();
        bind(jdbc.sql(INSERT), empresaId, data).update(key, "id");
        long id = key.getKeyAs(Number.class).longValue();
        insertLineas(id, data.lineas());
        return id;
    }

    void replace(long empresaId, long id, PolizaData data) {
        bind(jdbc.sql(UPDATE), empresaId, data).param("id", id).update();
        jdbc.sql("DELETE FROM lineas_polizas WHERE contenedor_poliza_id = :id").param("id", id).update();
        insertLineas(id, data.lineas());
    }

    private void insertLineas(long polizaId, List<LineaData> lineas) {
        LocalDateTime now = Timestamps.now();
        template.batchUpdate(INSERT_LINEA, lineas.stream()
                .map(l -> new Object[] {polizaId, l.cuentaId(), l.descripcion(),
                        Money.fromCents(l.cargo()), Money.fromCents(l.abono()), now, now})
                .toList());
    }

    private static JdbcClient.StatementSpec bind(JdbcClient.StatementSpec sql, long empresaId, PolizaData data) {
        return sql.param("empresaId", empresaId)
                .param("tipoPolizaId", data.tipoPolizaId())
                .param("descripcion", data.descripcion())
                .param("fecha", data.fecha())
                .param("cargos", Money.fromCents(DoubleEntry.totalCargos(data.lineas())))
                .param("abonos", Money.fromCents(DoubleEntry.totalAbonos(data.lineas())))
                .param("now", Timestamps.now());
    }

    private static PolizaSummary map(ResultSet rs, int row) throws SQLException {
        return new PolizaSummary(rs.getLong("id"), rs.getObject("fecha", LocalDate.class), rs.getString("descripcion"),
                Money.format(rs.getBigDecimal("total_cargos")), Money.format(rs.getBigDecimal("total_abonos")),
                rs.getBoolean("finalizado"),
                new TipoPolizaView(rs.getLong("tipo_id"), rs.getString("tipo"), rs.getString("tipo_descripcion")));
    }
}
