package dev.ledgerflow.reports.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Read-only queries over Laravel's accounting tables. SQL is kept to ANSI constructs
 * (COALESCE, SUM, CASE, derived tables) so it runs unchanged on PostgreSQL and MySQL.
 * Every report is produced with a fixed number of statements regardless of row count.
 */
@Repository
public class ReportRepository {

    /** Raw balanza row; amounts unrounded. */
    public record BalanzaRow(long id, String numero, String nombre,
                             BigDecimal cargosPeriodo, BigDecimal abonosPeriodo, BigDecimal saldo) {
    }

    public record PolizaRow(long id, LocalDate fecha, String tipo, String tipoDescripcion, String descripcion,
                            BigDecimal totalCargos, BigDecimal totalAbonos) {
    }

    public record LineaRow(long id, long polizaId, String cuentaNumero, String cuentaNombre, String descripcion,
                           BigDecimal cargo, BigDecimal abono) {
    }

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

    private final JdbcClient jdbc;

    public ReportRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Empresa> findEmpresa(long empresaId) {
        return jdbc.sql(FIND_EMPRESA)
                .param("empresaId", empresaId)
                .query((rs, n) -> new Empresa(rs.getLong("id"), rs.getString("nombre"), rs.getString("rfc")))
                .optional();
    }

    public List<BalanzaRow> balanza(long empresaId, DateRange range) {
        return jdbc.sql(BALANZA)
                .param("empresaId", empresaId)
                .param("desde", range.desde())
                .param("hasta", range.hasta())
                .query((rs, n) -> new BalanzaRow(
                        rs.getLong("id"),
                        rs.getString("numero"),
                        rs.getString("nombre"),
                        rs.getBigDecimal("cargos_periodo"),
                        rs.getBigDecimal("abonos_periodo"),
                        rs.getBigDecimal("saldo")))
                .list();
    }

    public List<PolizaRow> polizas(long empresaId, DateRange range) {
        return jdbc.sql(POLIZAS)
                .param("empresaId", empresaId)
                .param("desde", range.desde())
                .param("hasta", range.hasta())
                .query((rs, n) -> new PolizaRow(
                        rs.getLong("id"),
                        rs.getObject("fecha", LocalDate.class),
                        rs.getString("tipo"),
                        rs.getString("tipo_descripcion"),
                        rs.getString("descripcion"),
                        rs.getBigDecimal("total_cargos"),
                        rs.getBigDecimal("total_abonos")))
                .list();
    }

    public List<LineaRow> lineas(long empresaId, DateRange range) {
        return jdbc.sql(LINEAS)
                .param("empresaId", empresaId)
                .param("desde", range.desde())
                .param("hasta", range.hasta())
                .query((rs, n) -> new LineaRow(
                        rs.getLong("id"),
                        rs.getLong("contenedor_poliza_id"),
                        rs.getString("numero"),
                        rs.getString("nombre"),
                        rs.getString("descripcion"),
                        rs.getBigDecimal("cargo"),
                        rs.getBigDecimal("abono")))
                .list();
    }
}
