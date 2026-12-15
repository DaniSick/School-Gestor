package dev.ledgerflow.core.tipopoliza.adapter.out.persistence;

import dev.ledgerflow.core.shared.adapter.out.persistence.Timestamps;
import dev.ledgerflow.core.tipopoliza.application.port.out.TipoPolizaRepository;
import dev.ledgerflow.core.tipopoliza.domain.TipoPoliza;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
class JdbcTipoPolizaRepository implements TipoPolizaRepository {

    private static final String SELECT = "SELECT id, tipo, descripcion FROM tipos_polizas WHERE empresa_id = :empresaId";

    private final JdbcClient jdbc;

    JdbcTipoPolizaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<TipoPoliza> list(long empresaId) {
        return jdbc.sql(SELECT + " ORDER BY tipo, id").param("empresaId", empresaId)
                .query(JdbcTipoPolizaRepository::map).list();
    }

    @Override
    public Optional<TipoPoliza> find(long empresaId, long id) {
        return jdbc.sql(SELECT + " AND id = :id").param("empresaId", empresaId).param("id", id)
                .query(JdbcTipoPolizaRepository::map).optional();
    }

    @Override
    public boolean tipoTaken(long empresaId, String tipo, Long exceptId) {
        return jdbc.sql("SELECT COUNT(*) FROM tipos_polizas WHERE empresa_id = :empresaId AND tipo = :tipo AND id <> :exceptId")
                .param("empresaId", empresaId)
                .param("tipo", tipo)
                .param("exceptId", exceptId == null ? 0L : exceptId)
                .query(Long.class).single() > 0;
    }

    @Override
    public boolean inUse(long id) {
        return jdbc.sql("SELECT id FROM contenedores_polizas WHERE tipo_poliza_id = :id LIMIT 1")
                .param("id", id).query(Long.class).optional().isPresent();
    }

    @Override
    public long insert(long empresaId, String tipo, String descripcion) {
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

    @Override
    public void update(long empresaId, TipoPoliza tipoPoliza) {
        jdbc.sql("""
                        UPDATE tipos_polizas SET tipo = :tipo, descripcion = :descripcion, updated_at = :now
                        WHERE id = :id AND empresa_id = :empresaId
                        """)
                .param("tipo", tipoPoliza.tipo())
                .param("descripcion", tipoPoliza.descripcion(), Types.VARCHAR)
                .param("now", Timestamps.now())
                .param("id", tipoPoliza.id())
                .param("empresaId", empresaId)
                .update();
    }

    @Override
    public void delete(long empresaId, long id) {
        jdbc.sql("DELETE FROM tipos_polizas WHERE id = :id AND empresa_id = :empresaId")
                .param("id", id).param("empresaId", empresaId).update();
    }

    private static TipoPoliza map(ResultSet rs, int row) throws SQLException {
        return new TipoPoliza(rs.getLong("id"), rs.getString("tipo"), rs.getString("descripcion"));
    }
}
