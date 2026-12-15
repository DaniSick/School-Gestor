package dev.ledgerflow.core.empresa;

import dev.ledgerflow.core.support.PageRequest;
import dev.ledgerflow.core.support.Timestamps;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class EmpresaRepository {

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

    public EmpresaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<EmpresaView> page(PageRequest page) {
        return jdbc.sql(SELECT + "ORDER BY nombre, id LIMIT :size OFFSET :offset")
                .param("size", page.size())
                .param("offset", page.offset())
                .query(EmpresaRepository::map)
                .list();
    }

    long count() {
        return jdbc.sql("SELECT COUNT(*) FROM empresas").query(Long.class).single();
    }

    List<EmpresaOption> options() {
        return jdbc.sql("SELECT id, nombre FROM empresas ORDER BY nombre, id")
                .query((rs, n) -> new EmpresaOption(rs.getLong("id"), rs.getString("nombre")))
                .list();
    }

    Optional<EmpresaView> find(long id) {
        return jdbc.sql(SELECT + "WHERE id = :id").param("id", id).query(EmpresaRepository::map).optional();
    }

    boolean exists(long id) {
        return jdbc.sql("SELECT COUNT(*) FROM empresas WHERE id = :id").param("id", id).query(Long.class).single() > 0;
    }

    /** Row lock held until the end of the transaction; false when the empresa does not exist. */
    boolean lock(long id) {
        return jdbc.sql("SELECT id FROM empresas WHERE id = :id FOR UPDATE")
                .param("id", id).query(Long.class).optional().isPresent();
    }

    /** @param column trusted column name, never user input */
    boolean valueTaken(String column, String value, Long exceptId) {
        return jdbc.sql("SELECT COUNT(*) FROM empresas WHERE " + column + " = :value AND id <> :exceptId")
                .param("value", value)
                .param("exceptId", exceptId == null ? 0L : exceptId)
                .query(Long.class).single() > 0;
    }

    long insert(EmpresaData data) {
        GeneratedKeyHolder key = new GeneratedKeyHolder();
        bind(jdbc.sql(INSERT), data).update(key, "id");
        return key.getKeyAs(Number.class).longValue();
    }

    void update(long id, EmpresaData data) {
        bind(jdbc.sql(UPDATE), data).param("id", id).update();
    }

    void delete(long id) {
        jdbc.sql("DELETE FROM empresas WHERE id = :id").param("id", id).update();
    }

    private static JdbcClient.StatementSpec bind(JdbcClient.StatementSpec sql, EmpresaData data) {
        return sql.param("nombre", data.nombre())
                .param("razonSocial", data.razonSocial())
                .param("rfc", data.rfc())
                .param("direccion", data.direccion())
                .param("telefono", data.telefono())
                .param("email", data.email())
                .param("representanteLegal", data.representanteLegal())
                .param("fechaCreacion", data.fechaCreacion())
                .param("estatus", data.estatus())
                .param("now", Timestamps.now());
    }

    private static EmpresaView map(ResultSet rs, int row) throws SQLException {
        return new EmpresaView(rs.getLong("id"), rs.getString("nombre"), rs.getString("razon_social"),
                rs.getString("rfc"), rs.getString("direccion"), rs.getString("telefono"), rs.getString("email"),
                rs.getString("representante_legal"), rs.getObject("fecha_creacion", LocalDate.class),
                rs.getBoolean("estatus"));
    }
}
