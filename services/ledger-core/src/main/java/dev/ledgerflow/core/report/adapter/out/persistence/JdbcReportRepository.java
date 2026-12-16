package dev.ledgerflow.core.report.adapter.out.persistence;

import dev.ledgerflow.core.report.application.port.out.ReportRepository;
import dev.ledgerflow.core.report.domain.Balanza;
import dev.ledgerflow.core.report.domain.DateRange;
import dev.ledgerflow.core.report.domain.Diario;
import dev.ledgerflow.core.report.domain.ReportEmpresa;
import dev.ledgerflow.core.report.domain.Stats;
import dev.ledgerflow.core.shared.adapter.out.persistence.ScopeSql;
import dev.ledgerflow.core.shared.domain.EmpresaScope;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Read-only queries over the accounting tables. SQL is kept to ANSI constructs
 * (COALESCE, SUM, CASE, derived tables) so it runs unchanged on PostgreSQL and MySQL.
 * Every report is produced with a fixed number of statements regardless of row count.
 */
@Repository
class JdbcReportRepository implements ReportRepository {

    private static final String FIND_EMPRESA = """
            SELECT id, nombre, rfc
            FROM empresas
            WHERE id = :empresaId
            """;

    /*
     * One statement: movements of finalized pólizas up to :hasta aggregated per cuenta in a derived table,
     * then LEFT JOINed to the empresa's detail accounts so accounts without movements still appear.
     */
    private static final String BALANZA = """
            SELECT c.id, c.numero, c.nombre,
                   COALESCE(m.cargos_periodo, 0) AS cargos_periodo,
                   COALESCE(m.abonos_periodo, 0) AS abonos_periodo,
                   COALESCE(m.total_cargos, 0) - COALESCE(m.total_abonos, 0) AS saldo
            FROM cuentas c
            LEFT JOIN (
                SELECT l.cuenta_id,
                       SUM(CASE WHEN cp.fecha >= :desde THEN l.cargo ELSE 0 END) AS cargos_periodo,
                       SUM(CASE WHEN cp.fecha >= :desde THEN l.abono ELSE 0 END) AS abonos_periodo,
                       SUM(l.cargo) AS total_cargos,
                       SUM(l.abono) AS total_abonos
                FROM lineas_polizas l
                JOIN contenedores_polizas cp ON cp.id = l.contenedor_poliza_id
                WHERE cp.empresa_id = :empresaId
                  AND cp.finalizado = TRUE
                  AND cp.fecha <= :hasta
                GROUP BY l.cuenta_id
            ) m ON m.cuenta_id = c.id
            WHERE c.empresa_id = :empresaId
              AND c.tipo = 'detalle'
            ORDER BY c.numero, c.id
            """;

    private static final String POLIZAS = """
            SELECT cp.id, cp.fecha, tp.tipo, tp.descripcion AS tipo_descripcion, cp.descripcion,
                   cp.total_cargos, cp.total_abonos
            FROM contenedores_polizas cp
            LEFT JOIN tipos_polizas tp ON tp.id = cp.tipo_poliza_id
            WHERE cp.empresa_id = :empresaId
              AND cp.finalizado = TRUE
              AND cp.fecha >= :desde
              AND cp.fecha <= :hasta
            ORDER BY cp.fecha, cp.id
            """;

    private static final String LINEAS = """
            SELECT l.id, l.contenedor_poliza_id, c.numero, c.nombre, l.descripcion, l.cargo, l.abono
            FROM lineas_polizas l
            JOIN contenedores_polizas cp ON cp.id = l.contenedor_poliza_id
            JOIN cuentas c ON c.id = l.cuenta_id
            WHERE cp.empresa_id = :empresaId
              AND cp.finalizado = TRUE
              AND cp.fecha >= :desde
              AND cp.fecha <= :hasta
            ORDER BY l.contenedor_poliza_id, l.id
            """;

    /** Takes the scope condition on the empresa id, then twice on empresa_id. */
    private static final String STATS = """
            SELECT (SELECT COUNT(*) FROM empresas WHERE %1$s) AS empresas,
                   (SELECT COUNT(*) FROM cuentas WHERE %2$s) AS cuentas,
                   (SELECT COUNT(*) FROM contenedores_polizas WHERE %2$s) AS polizas
            """;

    private final JdbcClient jdbc;

    JdbcReportRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<ReportEmpresa> findEmpresa(long empresaId) {
        return jdbc.sql(FIND_EMPRESA)
                .param("empresaId", empresaId)
                .query((rs, n) -> new ReportEmpresa(rs.getLong("id"), rs.getString("nombre"), rs.getString("rfc")))
                .optional();
    }

    @Override
    public List<Balanza.Cuenta> balanza(long empresaId, DateRange range) {
        return jdbc.sql(BALANZA)
                .param("empresaId", empresaId)
                .param("desde", range.desde())
                .param("hasta", range.hasta())
                .query((rs, n) -> new Balanza.Cuenta(
                        rs.getLong("id"),
                        rs.getString("numero"),
                        rs.getString("nombre"),
                        rs.getBigDecimal("cargos_periodo"),
                        rs.getBigDecimal("abonos_periodo"),
                        rs.getBigDecimal("saldo")))
                .list();
    }

    /** Two statements, whatever the number of entries. */
    @Override
    public List<Diario.Poliza> diario(long empresaId, DateRange range) {
        Map<Long, List<Diario.Linea>> lineas = lineasByPoliza(empresaId, range);
        return jdbc.sql(POLIZAS)
                .param("empresaId", empresaId)
                .param("desde", range.desde())
                .param("hasta", range.hasta())
                .query((rs, n) -> new Diario.Poliza(
                        rs.getLong("id"),
                        rs.getObject("fecha", LocalDate.class),
                        rs.getString("tipo"),
                        rs.getString("tipo_descripcion"),
                        rs.getString("descripcion"),
                        rs.getBigDecimal("total_cargos"),
                        rs.getBigDecimal("total_abonos"),
                        lineas.getOrDefault(rs.getLong("id"), List.of())))
                .list();
    }

    private Map<Long, List<Diario.Linea>> lineasByPoliza(long empresaId, DateRange range) {
        Map<Long, List<Diario.Linea>> lineas = new HashMap<>();
        jdbc.sql(LINEAS)
                .param("empresaId", empresaId)
                .param("desde", range.desde())
                .param("hasta", range.hasta())
                .query(rs -> {
                    lineas.computeIfAbsent(rs.getLong("contenedor_poliza_id"), id -> new ArrayList<>())
                            .add(new Diario.Linea(
                                    rs.getString("numero"),
                                    rs.getString("nombre"),
                                    rs.getString("descripcion"),
                                    rs.getBigDecimal("cargo"),
                                    rs.getBigDecimal("abono")));
                });
        return lineas;
    }

    @Override
    public Stats stats(EmpresaScope scope) {
        return jdbc.sql(STATS.formatted(ScopeSql.condition(scope, "id"), ScopeSql.condition(scope, "empresa_id")))
                .param(ScopeSql.PARAM, scope.ids())
                .query((rs, n) -> new Stats(rs.getLong("empresas"), rs.getLong("cuentas"), rs.getLong("polizas")))
                .single();
    }
}
