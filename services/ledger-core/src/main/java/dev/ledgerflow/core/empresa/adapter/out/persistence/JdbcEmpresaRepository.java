package dev.ledgerflow.core.empresa.adapter.out.persistence;

import dev.ledgerflow.core.empresa.application.port.out.EmpresaRepository;
import dev.ledgerflow.core.empresa.domain.Empresa;
import dev.ledgerflow.core.empresa.domain.EmpresaData;
import dev.ledgerflow.core.empresa.domain.EmpresaOption;
import dev.ledgerflow.core.empresa.domain.Rfc;
import dev.ledgerflow.core.shared.adapter.out.persistence.ScopeSql;
import dev.ledgerflow.core.shared.adapter.out.persistence.Timestamps;
import dev.ledgerflow.core.shared.domain.EmpresaScope;
import dev.ledgerflow.core.shared.domain.Page;
import dev.ledgerflow.core.shared.domain.PageRequest;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
class JdbcEmpresaRepository implements EmpresaRepository {

    private static final String SELECT = """
            SELECT id, nombre, razon_social, rfc, direccion, telefono, email, representante_legal, fecha_creacion, estatus
            FROM empresas
            """;

    private static final String INSERT = """
            INSERT INTO empresas (nombre, razon_social, rfc, direccion, telefono, email, representante_legal,
                                  fecha_creacion, estatus, created_at, updated_at)
            VALUES (:nombre, :razonSocial, :rfc, :direccion, :telefono, :email, :representanteLegal,
                    :fechaCreacion, :estatus, :now, :now)
            """;

    private static final String UPDATE = """
            UPDATE empresas
            SET nombre = :nombre, razon_social = :razonSocial, rfc = :rfc, direccion = :direccion, telefono = :telefono,
                email = :email, representante_legal = :representanteLegal, fecha_creacion = :fechaCreacion,
                estatus = :estatus, updated_at = :now
            WHERE id = :id
            """;

    private final JdbcClient jdbc;

    JdbcEmpresaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Page<Empresa> page(EmpresaScope scope, PageRequest page) {
        String where = "WHERE " + ScopeSql.condition(scope, "id") + " ";
        List<Empresa> items = jdbc.sql(SELECT + where + "ORDER BY nombre, id LIMIT :size OFFSET :offset")
                .param(ScopeSql.PARAM, scope.ids())
                .param("size", page.size())
                .param("offset", page.offset())
                .query(JdbcEmpresaRepository::map)
                .list();
        return new Page<>(items, jdbc.sql("SELECT COUNT(*) FROM empresas " + where)
                .param(ScopeSql.PARAM, scope.ids())
                .query(Long.class).single());
    }

    @Override
    public List<EmpresaOption> options(EmpresaScope scope) {
        return jdbc.sql("SELECT id, nombre FROM empresas WHERE " + ScopeSql.condition(scope, "id") + " ORDER BY nombre, id")
                .param(ScopeSql.PARAM, scope.ids())
                .query((rs, n) -> new EmpresaOption(rs.getLong("id"), rs.getString("nombre")))
                .list();
    }

    @Override
    public Optional<Empresa> find(long id) {
        return jdbc.sql(SELECT + "WHERE id = :id").param("id", id).query(JdbcEmpresaRepository::map).optional();
    }

    @Override
    public boolean exists(long id) {
        return jdbc.sql("SELECT COUNT(*) FROM empresas WHERE id = :id").param("id", id).query(Long.class).single() > 0;
    }

    @Override
    public boolean lock(long id) {
        return jdbc.sql("SELECT id FROM empresas WHERE id = :id FOR UPDATE")
                .param("id", id).query(Long.class).optional().isPresent();
    }

    @Override
    public boolean nombreTaken(String nombre, Long exceptId) {
        return valueTaken("nombre", nombre, exceptId);
    }

    @Override
    public boolean rfcTaken(Rfc rfc, Long exceptId) {
        return valueTaken("rfc", rfc.value(), exceptId);
    }

    /** @param column trusted column name, never user input */
    private boolean valueTaken(String column, String value, Long exceptId) {
        return jdbc.sql("SELECT COUNT(*) FROM empresas WHERE " + column + " = :value AND id <> :exceptId")
                .param("value", value)
                .param("exceptId", exceptId == null ? 0L : exceptId)
                .query(Long.class).single() > 0;
    }

    @Override
    public long insert(EmpresaData data) {
        GeneratedKeyHolder key = new GeneratedKeyHolder();
        bind(jdbc.sql(INSERT), data).update(key, "id");
        return key.getKeyAs(Number.class).longValue();
    }

    @Override
    public void update(long id, EmpresaData data) {
        bind(jdbc.sql(UPDATE), data).param("id", id).update();
    }

    @Override
    public void delete(long id) {
        jdbc.sql("DELETE FROM empresas WHERE id = :id").param("id", id).update();
    }

    private static JdbcClient.StatementSpec bind(JdbcClient.StatementSpec sql, EmpresaData data) {
        return sql.param("nombre", data.nombre())
                .param("razonSocial", data.razonSocial())
                .param("rfc", data.rfc().value())
                .param("direccion", data.direccion())
                .param("telefono", data.telefono())
                .param("email", data.email())
                .param("representanteLegal", data.representanteLegal())
                .param("fechaCreacion", data.fechaCreacion())
                .param("estatus", data.estatus())
                .param("now", Timestamps.now());
    }

    private static Empresa map(ResultSet rs, int row) throws SQLException {
        return new Empresa(rs.getLong("id"), new EmpresaData(rs.getString("nombre"), rs.getString("razon_social"),
                new Rfc(rs.getString("rfc")), rs.getString("direccion"), rs.getString("telefono"), rs.getString("email"),
                rs.getString("representante_legal"), rs.getObject("fecha_creacion", LocalDate.class),
                rs.getBoolean("estatus")));
    }
}
