package dev.ledgerflow.core.poliza.adapter.out.persistence;

import dev.ledgerflow.core.poliza.application.port.out.PolizaRepository;
import dev.ledgerflow.core.poliza.domain.Poliza;
import dev.ledgerflow.core.poliza.domain.PolizaData;
import dev.ledgerflow.core.poliza.domain.PolizaHeader;
import dev.ledgerflow.core.shared.adapter.out.persistence.Timestamps;
import dev.ledgerflow.core.shared.domain.Money;
import dev.ledgerflow.core.shared.domain.Movement;
import dev.ledgerflow.core.shared.domain.Page;
import dev.ledgerflow.core.shared.domain.PageRequest;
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
class JdbcPolizaRepository implements PolizaRepository {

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

    JdbcPolizaRepository(JdbcClient jdbc, JdbcTemplate template) {
        this.jdbc = jdbc;
        this.template = template;
    }

    @Override
    public Page<PolizaHeader> page(long empresaId, PageRequest page) {
        List<PolizaHeader> items = jdbc.sql(SELECT + "ORDER BY p.fecha DESC, p.id DESC LIMIT :size OFFSET :offset")
                .param("empresaId", empresaId)
                .param("size", page.size())
                .param("offset", page.offset())
                .query(JdbcPolizaRepository::map)
                .list();
        long total = jdbc.sql("SELECT COUNT(*) FROM contenedores_polizas WHERE empresa_id = :empresaId")
                .param("empresaId", empresaId).query(Long.class).single();
        return new Page<>(items, total);
    }

    @Override
    public Optional<Poliza> find(long empresaId, long id) {
        return jdbc.sql(SELECT + "AND p.id = :id").param("empresaId", empresaId).param("id", id)
                .query(JdbcPolizaRepository::map).optional()
                .map(header -> new Poliza(header, lineas(id)));
    }

    private List<Poliza.Linea> lineas(long polizaId) {
        return jdbc.sql(LINEAS).param("polizaId", polizaId)
                .query((rs, n) -> new Poliza.Linea(rs.getLong("id"), rs.getString("descripcion"),
                        Money.toCents(rs.getBigDecimal("cargo")), Money.toCents(rs.getBigDecimal("abono")),
                        new Poliza.Cuenta(rs.getLong("cuenta_id"), rs.getString("numero"), rs.getString("nombre"))))
                .list();
    }

    @Override
    public boolean lock(long empresaId, long id) {
        return jdbc.sql("SELECT id FROM contenedores_polizas WHERE id = :id AND empresa_id = :empresaId FOR UPDATE")
                .param("id", id).param("empresaId", empresaId).query(Long.class).optional().isPresent();
    }

    @Override
    public List<Movement> movements(long polizaId) {
        return jdbc.sql("SELECT cuenta_id, cargo, abono FROM lineas_polizas WHERE contenedor_poliza_id = :polizaId")
                .param("polizaId", polizaId)
                .query((rs, n) -> new Movement(rs.getLong("cuenta_id"),
                        Money.toCents(rs.getBigDecimal("cargo")), Money.toCents(rs.getBigDecimal("abono"))))
                .list();
    }

    @Override
    public long insert(long empresaId, PolizaData data) {
        GeneratedKeyHolder key = new GeneratedKeyHolder();
        bind(jdbc.sql(INSERT), empresaId, data).update(key, "id");
        long id = key.getKeyAs(Number.class).longValue();
        insertLineas(id, data.lineas());
        return id;
    }

    @Override
    public void replace(long empresaId, long id, PolizaData data) {
        bind(jdbc.sql(UPDATE), empresaId, data).param("id", id).update();
        jdbc.sql("DELETE FROM lineas_polizas WHERE contenedor_poliza_id = :id").param("id", id).update();
        insertLineas(id, data.lineas());
    }

    private void insertLineas(long polizaId, List<PolizaData.Linea> lineas) {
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
                .param("cargos", Money.fromCents(data.totalCargos()))
                .param("abonos", Money.fromCents(data.totalAbonos()))
                .param("now", Timestamps.now());
    }

    private static PolizaHeader map(ResultSet rs, int row) throws SQLException {
        return new PolizaHeader(rs.getLong("id"), rs.getObject("fecha", LocalDate.class), rs.getString("descripcion"),
                Money.toCents(rs.getBigDecimal("total_cargos")), Money.toCents(rs.getBigDecimal("total_abonos")),
                rs.getBoolean("finalizado"),
                new PolizaHeader.Tipo(rs.getLong("tipo_id"), rs.getString("tipo"), rs.getString("tipo_descripcion")));
    }
}
