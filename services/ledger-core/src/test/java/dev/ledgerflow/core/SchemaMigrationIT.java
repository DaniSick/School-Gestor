package dev.ledgerflow.core;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ledgerflow.core.empresa.application.port.in.ManageEmpresas;
import dev.ledgerflow.core.empresa.domain.EmpresaData;
import dev.ledgerflow.core.empresa.domain.Rfc;
import dev.ledgerflow.core.poliza.application.port.in.ManagePolizas;
import dev.ledgerflow.core.poliza.domain.PolizaData;
import dev.ledgerflow.core.shared.domain.Submission;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

/** Starts the service, with its production Flyway settings, on databases in different initial states. */
class SchemaMigrationIT {

    private static final String[] TABLES = {"empresas", "cuentas", "tipos_polizas", "contenedores_polizas", "lineas_polizas"};

    private static final String[] LARAVEL_DATA = {
        "INSERT INTO roles (id, name) VALUES (2, 'User')",
        "INSERT INTO users (id, name, email, password) VALUES (1, 'Ana', 'ana@example.com', 'x')",
        "INSERT INTO empresas (nombre, razon_social, rfc, direccion, telefono, email, representante_legal, fecha_creacion)"
                + " VALUES ('Acme', 'Acme SA', 'ACM010101AB1', 'C 1', '555', 'a@example.com', 'Juan', '2020-01-01')",
        "INSERT INTO cuentas (empresa_id, numero, nombre, tipo, cargo) SELECT id, '1101', 'Caja', 'detalle', 12.34 FROM empresas",
        "INSERT INTO tipos_polizas (empresa_id, tipo) SELECT id, 'Dr' FROM empresas",
        "INSERT INTO contenedores_polizas (empresa_id, tipo_poliza_id, descripcion, fecha, total_cargos, total_abonos, finalizado)"
                + " SELECT empresa_id, id, 'Saldo', '2026-01-01', 12.34, 12.34, TRUE FROM tipos_polizas",
        "INSERT INTO lineas_polizas (contenedor_poliza_id, cuenta_id, cargo) SELECT p.id, c.id, 12.34"
                + " FROM contenedores_polizas p JOIN cuentas c ON c.empresa_id = p.empresa_id"};

    @Test
    void emptyDatabaseGetsTheSchemaLaravelUsedToCreate() throws Exception {
        TestDatabase.create("from_laravel");
        runScript("from_laravel");
        TestDatabase.create("from_empty");

        start("from_empty", context -> {
            assertThat(history(context)).containsExactly("1 accounting schema true");
            postAnEntry(context);
        });

        assertThat(schema("from_empty", false, TABLES)).isEqualTo(schema("from_laravel", false, TABLES));
    }

    @Test
    void existingLaravelDatabaseIsLeftIntact() throws Exception {
        TestDatabase.create("existing");
        runScript("existing");
        inDatabase("existing", jdbc -> {
            for (String sql : LARAVEL_DATA) {
                jdbc.sql(sql).update();
            }
        });
        String[] tables = {"empresas", "cuentas", "tipos_polizas", "contenedores_polizas", "lineas_polizas", "users", "roles", "migrations"};
        List<String> schemaBefore = schema("existing", true, tables);
        List<Object> dataBefore = data("existing", tables);

        start("existing", context -> assertThat(history(context))
                .hasSize(2)
                .satisfies(h -> assertThat(h.get(0)).startsWith("0 "), h -> assertThat(h.get(1)).startsWith("1 ").endsWith(" true")));

        assertThat(schema("existing", true, tables)).isEqualTo(schemaBefore);
        assertThat(data("existing", tables)).isEqualTo(dataBefore);

        // Restarting applies nothing, and the service can write to the columns as Laravel created them.
        start("existing", context -> {
            assertThat(history(context)).hasSize(2);
            postAnEntry(context);
        });
    }

    @Test
    void freshDatabaseWithOnlyLaravelsOwnTables() throws Exception {
        TestDatabase.create("users_only");
        inDatabase("users_only", jdbc -> jdbc.sql("CREATE TABLE users (id bigint PRIMARY KEY, name varchar(255))").update());
        start("users_only", context -> {
            assertThat(history(context)).hasSize(2);
            postAnEntry(context);
        });
    }

    @Test
    void missingReportingIndexesAreAdded() throws Exception {
        TestDatabase.create("no_indexes");
        runScript("no_indexes");
        List<String> complete = schema("no_indexes", true, TABLES);
        inDatabase("no_indexes", jdbc -> {
            if (TestDatabase.MYSQL) {
                // Before the reporting index existed, InnoDB kept one for the foreign key.
                jdbc.sql("CREATE INDEX contenedores_polizas_empresa_id_foreign ON contenedores_polizas (empresa_id)").update();
                jdbc.sql("DROP INDEX contenedores_polizas_reporting_idx ON contenedores_polizas").update();
            } else {
                jdbc.sql("DROP INDEX contenedores_polizas_reporting_idx").update();
                jdbc.sql("DROP INDEX lineas_polizas_contenedor_poliza_id_index").update();
                jdbc.sql("DROP INDEX lineas_polizas_cuenta_id_index").update();
                jdbc.sql("DROP INDEX cuentas_parent_id_index").update();
            }
        });
        assertThat(schema("no_indexes", true, TABLES)).isNotEqualTo(complete);

        start("no_indexes", context -> { });

        assertThat(schema("no_indexes", true, TABLES)).containsAll(complete);
    }

    private static void start(String database, Consumer<ConfigurableApplicationContext> check) {
        try (ConfigurableApplicationContext context = new SpringApplicationBuilder(LedgerCoreApplication.class)
                .web(WebApplicationType.NONE)
                .profiles("test")
                .properties(TestDatabase.settings(database))
                .run()) {
            check.accept(context);
        }
    }

    private static List<String> history(ConfigurableApplicationContext context) {
        return context.getBean(JdbcClient.class)
                .sql("SELECT version, description, success FROM ledger_schema_history ORDER BY installed_rank")
                .query((rs, n) -> rs.getString("version") + " " + rs.getString("description") + " " + rs.getBoolean("success"))
                .list();
    }

    private static void postAnEntry(ConfigurableApplicationContext context) {
        long empresa = context.getBean(ManageEmpresas.class).create(Submission.of(new EmpresaData("Nueva", "Nueva SA",
                new Rfc("NUE010101AB1"), "C 1", "555", "n@example.com", "Juan", LocalDate.of(2020, 1, 1), null))).id();
        JdbcClient jdbc = context.getBean(JdbcClient.class);
        List<Long> cuentas = jdbc.sql("SELECT id FROM cuentas WHERE empresa_id = ? AND tipo = 'detalle' ORDER BY numero")
                .params(empresa).query(Long.class).list();
        Long tipo = jdbc.sql("SELECT MIN(id) FROM tipos_polizas WHERE empresa_id = ?").params(empresa).query(Long.class).single();
        PolizaData data = new PolizaData(tipo, "x", LocalDate.of(2026, 1, 1), List.of(
                new PolizaData.Linea(cuentas.get(0), null, 100L, 0L),
                new PolizaData.Linea(cuentas.get(1), null, 0L, 100L)));
        assertThat(context.getBean(ManagePolizas.class).create(empresa, Submission.of(data)).header().totalCargos())
                .isEqualTo(100);
    }

    private static void runScript(String database) throws SQLException {
        try (Connection connection = TestDatabase.connect(database)) {
            ScriptUtils.executeSqlScript(connection,
                    new ClassPathResource("laravel/" + (TestDatabase.MYSQL ? "mysql" : "postgresql") + ".sql"));
        }
    }

    private static void inDatabase(String database, Consumer<JdbcClient> work) throws SQLException {
        try (Connection connection = TestDatabase.connect(database)) {
            work.accept(JdbcClient.create(new SingleConnectionDataSource(connection, true)));
        }
    }

    private static List<Object> data(String database, String... tables) throws SQLException {
        List<Object> data = new ArrayList<>();
        inDatabase(database, jdbc -> {
            for (String table : tables) {
                data.add(jdbc.sql("SELECT * FROM " + table + " ORDER BY id").query().listOfRows());
            }
        });
        return data;
    }

    /**
     * Columns, indexes and foreign keys of the tables.
     *
     * @param withTipo whether to include the type of cuentas.tipo, the only intended difference with Laravel's schema
     */
    private static List<String> schema(String database, boolean withTipo, String... tables) throws SQLException {
        TreeSet<String> schema = new TreeSet<>();
        try (Connection connection = TestDatabase.connect(database)) {
            DatabaseMetaData meta = connection.getMetaData();
            String catalog = connection.getCatalog();
            String namespace = connection.getSchema();
            for (String table : tables) {
                try (ResultSet rs = meta.getColumns(catalog, namespace, table, null)) {
                    while (rs.next()) {
                        String column = table + "." + rs.getString("COLUMN_NAME");
                        String type = rs.getString("TYPE_NAME") + "(" + rs.getInt("COLUMN_SIZE") + "," + rs.getInt("DECIMAL_DIGITS") + ")";
                        String defaultValue = String.valueOf(rs.getString("COLUMN_DEF")).replaceAll("::[a-z]+", "").replace("'", "");
                        schema.add("column " + column + " " + (withTipo || !column.equals("cuentas.tipo") ? type : "")
                                + " nullable=" + rs.getString("IS_NULLABLE") + " default=" + defaultValue);
                    }
                }
                try (ResultSet rs = meta.getIndexInfo(catalog, namespace, table, false, true)) {
                    while (rs.next()) {
                        if (rs.getString("INDEX_NAME") != null) {
                            schema.add("index " + table + "." + rs.getString("INDEX_NAME") + " unique=" + !rs.getBoolean("NON_UNIQUE")
                                    + " " + rs.getShort("ORDINAL_POSITION") + ":" + rs.getString("COLUMN_NAME"));
                        }
                    }
                }
                try (ResultSet rs = meta.getImportedKeys(catalog, namespace, table)) {
                    while (rs.next()) {
                        schema.add("fk " + rs.getString("FK_NAME") + " " + table + "." + rs.getString("FKCOLUMN_NAME") + " -> "
                                + rs.getString("PKTABLE_NAME") + "." + rs.getString("PKCOLUMN_NAME")
                                + " onDelete=" + rs.getShort("DELETE_RULE"));
                    }
                }
            }
        }
        assertThat(schema).isNotEmpty();
        return List.copyOf(schema);
    }
}
