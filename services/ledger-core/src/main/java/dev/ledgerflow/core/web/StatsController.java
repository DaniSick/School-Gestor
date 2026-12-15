package dev.ledgerflow.core.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Dashboard", description = "Global counters")
public class StatsController {

    private static final String COUNTS = """
            SELECT (SELECT COUNT(*) FROM empresas) AS empresas,
                   (SELECT COUNT(*) FROM cuentas) AS cuentas,
                   (SELECT COUNT(*) FROM contenedores_polizas) AS polizas
            """;

    public record Stats(long empresas, long cuentas, long polizas) {
    }

    private final JdbcClient jdbc;

    public StatsController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping(value = "/api/v1/stats", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(operationId = "getStats", summary = "Number of companies, accounts and journal entries")
    public Stats stats() {
        return jdbc.sql(COUNTS)
                .query((rs, n) -> new Stats(rs.getLong("empresas"), rs.getLong("cuentas"), rs.getLong("polizas")))
                .single();
    }
}
