package dev.ledgerflow.core.tipopoliza;

import dev.ledgerflow.core.support.Timestamps;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class TipoPolizaRepository {

    private static final String SELECT = "SELECT id, tipo, descripcion FROM tipos_polizas WHERE empresa_id = :empresaId";

    private final JdbcClient jdbc;

    public TipoPolizaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<TipoPolizaView> list(long empresaId) {
        return jdbc.sql(SELECT + " ORDER BY tipo, id").param("empresaId", empresaId)
                .query(TipoPolizaRepository::map).list();
    }

    public Optional<TipoPolizaView> find(long empresaId, long id) {
        return jdbc.sql(SELECT + " AND id = :id").param("empresaId", empresaId).param("id", id)
                .query(TipoPolizaRepository::map).optional();
    }

    boolean tipoTaken(long empresaId, String tipo, Long exceptId) {
        return jdbc.sql("SELECT COUNT(*) FROM tipos_polizas WHERE empresa_id = :empresaId AND tipo = :tipo AND id <> :exceptId")
                .param("empresaId", empresaId)
                .param("tipo", tipo)
                .param("exceptId", exceptId == null ? 0L : exceptId)
                .query(Long.class).single() > 0;
    }

    boolean inUse(long id) {
        return jdbc.sql("SELECT id FROM contenedores_polizas WHERE tipo_poliza_id = :id LIMIT 1")
                .param("id", id).query(Long.class).optional().isPresent();
    }

    long insert(long empresaId, String tipo, String descripcion) {
        GeneratedKeyHolder key = new GeneratedKeyHolder();
        jdbc.sql("""
                        INSERT INTO tipos_polizas (empresa_id, tipo, descripcion, created_at, updated_at)
                        VALUES (:empresaId, :tipo, :descripcion, :now, :now)
                        """)
                .param("empresaId", empresaId)
                .param("tipo", tipo)
                .param("descripcion", descripcion, Types.VARCHAR)
                .param("now", Timestamps.now())
                .update(key, "id");
        return key.getKeyAs(Number.class).longValue();
    }

    void update(long empresaId, long id, String tipo, String descripcion) {
        jdbc.sql("""
                        UPDATE tipos_polizas SET tipo = :tipo, descripcion = :descripcion, updated_at = :now
                        WHERE id = :id AND empresa_id = :empresaId
                        """)
                .param("tipo", tipo)
                .param("descripcion", descripcion, Types.VARCHAR)
                .param("now", Timestamps.now())
                .param("id", id)
                .param("empresaId", empresaId)
                .update();
    }

    void delete(long empresaId, long id) {
        jdbc.sql("DELETE FROM tipos_polizas WHERE id = :id AND empresa_id = :empresaId")
                .param("id", id).param("empresaId", empresaId).update();
    }

    private static TipoPolizaView map(ResultSet rs, int row) throws SQLException {
        return new TipoPolizaView(rs.getLong("id"), rs.getString("tipo"), rs.getString("descripcion"));
    }
}
