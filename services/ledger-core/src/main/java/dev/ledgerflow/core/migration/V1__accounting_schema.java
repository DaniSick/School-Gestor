package dev.ledgerflow.core.migration;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/**
 * Takes ownership of the accounting tables. Every table and index is created only when it is missing, so this is a
 * no-op on databases whose tables were created by the Laravel migrations and a full install on new ones. Names and
 * types are the ones Laravel generated, except {@code cuentas.tipo}: varchar(20) plus CHECK on both engines, where
 * existing databases keep their ENUM (MySQL) or varchar(255) plus CHECK (PostgreSQL).
 */
@SuppressWarnings("java:S101") // Flyway derives version and description from the class name
public class V1__accounting_schema extends BaseJavaMigration {

    private static final String EMPRESAS = """
            CREATE TABLE empresas (
                id ${pk},
                nombre varchar(255) NOT NULL,
                razon_social varchar(255) NOT NULL,
                rfc varchar(255) NOT NULL,
                direccion varchar(255) NOT NULL,
                telefono varchar(255) NOT NULL,
                email varchar(255) NOT NULL,
                representante_legal varchar(255) NOT NULL,
                fecha_creacion date NOT NULL,
                estatus boolean NOT NULL DEFAULT true,
                created_at ${timestamp} NULL,
                updated_at ${timestamp} NULL,
                CONSTRAINT empresas_nombre_unique UNIQUE (nombre),
                CONSTRAINT empresas_rfc_unique UNIQUE (rfc)
            )${options}""";

    private static final String CUENTAS = """
            CREATE TABLE cuentas (
                id ${pk},
                empresa_id ${fk} NOT NULL,
                parent_id ${fk} NULL,
                numero varchar(255) NOT NULL,
                nombre varchar(255) NOT NULL,
                tipo varchar(20) NOT NULL,
                haber decimal(15, 2) NOT NULL DEFAULT 0,
                cargo decimal(15, 2) NOT NULL DEFAULT 0,
                created_at ${timestamp} NULL,
                updated_at ${timestamp} NULL,
                CONSTRAINT cuentas_tipo_check CHECK (tipo IN ('acumulativa', 'detalle')),
                CONSTRAINT cuentas_empresa_id_numero_unique UNIQUE (empresa_id, numero),
                CONSTRAINT cuentas_empresa_id_foreign FOREIGN KEY (empresa_id) REFERENCES empresas (id) ON DELETE CASCADE,
                CONSTRAINT cuentas_parent_id_foreign FOREIGN KEY (parent_id) REFERENCES cuentas (id) ON DELETE CASCADE
            )${options}""";

    private static final String TIPOS_POLIZAS = """
            CREATE TABLE tipos_polizas (
                id ${pk},
                empresa_id ${fk} NOT NULL,
                tipo varchar(255) NOT NULL,
                descripcion text NULL,
                created_at ${timestamp} NULL,
                updated_at ${timestamp} NULL,
                CONSTRAINT tipos_polizas_empresa_id_foreign FOREIGN KEY (empresa_id) REFERENCES empresas (id) ON DELETE CASCADE
            )${options}""";

    private static final String CONTENEDORES_POLIZAS = """
            CREATE TABLE contenedores_polizas (
                id ${pk},
                empresa_id ${fk} NOT NULL,
                tipo_poliza_id ${fk} NOT NULL,
                descripcion varchar(255) NOT NULL,
                fecha date NOT NULL,
                total_cargos decimal(15, 2) NOT NULL DEFAULT 0,
                total_abonos decimal(15, 2) NOT NULL DEFAULT 0,
                finalizado boolean NOT NULL DEFAULT false,
                created_at ${timestamp} NULL,
                updated_at ${timestamp} NULL,
                CONSTRAINT contenedores_polizas_empresa_id_foreign FOREIGN KEY (empresa_id)
                    REFERENCES empresas (id) ON DELETE CASCADE,
                CONSTRAINT contenedores_polizas_tipo_poliza_id_foreign FOREIGN KEY (tipo_poliza_id)
                    REFERENCES tipos_polizas (id) ON DELETE CASCADE
            )${options}""";

    private static final String LINEAS_POLIZAS = """
            CREATE TABLE lineas_polizas (
                id ${pk},
                contenedor_poliza_id ${fk} NOT NULL,
                cuenta_id ${fk} NOT NULL,
                descripcion text NULL,
                cargo decimal(15, 2) NOT NULL DEFAULT 0,
                abono decimal(15, 2) NOT NULL DEFAULT 0,
                created_at ${timestamp} NULL,
                updated_at ${timestamp} NULL,
                CONSTRAINT lineas_polizas_contenedor_poliza_id_foreign FOREIGN KEY (contenedor_poliza_id)
                    REFERENCES contenedores_polizas (id) ON DELETE CASCADE,
                CONSTRAINT lineas_polizas_cuenta_id_foreign FOREIGN KEY (cuenta_id)
                    REFERENCES cuentas (id) ON DELETE CASCADE
            )${options}""";

    private static final Map<String, String> POSTGRESQL = Map.of(
            "${pk}", "bigserial PRIMARY KEY",
            "${fk}", "bigint",
            "${timestamp}", "timestamp(0)",
            "${options}", "");

    private static final Map<String, String> MYSQL = Map.of(
            "${pk}", "bigint unsigned NOT NULL AUTO_INCREMENT PRIMARY KEY",
            "${fk}", "bigint unsigned",
            "${timestamp}", "timestamp",
            "${options}", " ENGINE = InnoDB DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");

    @Override
    public void migrate(Context context) throws SQLException {
        Connection connection = context.getConnection();
        boolean mysql = connection.getMetaData().getDatabaseProductName().equalsIgnoreCase("MySQL");
        Schema schema = new Schema(connection, mysql);

        schema.table("empresas", EMPRESAS);
        schema.table("cuentas", CUENTAS);
        schema.table("tipos_polizas", TIPOS_POLIZAS);
        schema.table("contenedores_polizas", CONTENEDORES_POLIZAS);
        schema.table("lineas_polizas", LINEAS_POLIZAS);

        schema.index("empresas", "empresas_nombre_index", "nombre");
        schema.index("empresas", "empresas_rfc_index", "rfc");
        schema.index("contenedores_polizas", "contenedores_polizas_reporting_idx", "empresa_id, finalizado, fecha");
        if (!mysql) {
            // InnoDB indexes foreign keys by itself; PostgreSQL does not.
            schema.foreignKeyIndex("lineas_polizas", "contenedor_poliza_id");
            schema.foreignKeyIndex("lineas_polizas", "cuenta_id");
            schema.foreignKeyIndex("cuentas", "parent_id");
        }
    }

    private record Schema(Connection connection, boolean mysql) {

        void table(String name, String ddl) throws SQLException {
            DatabaseMetaData meta = connection.getMetaData();
            try (ResultSet rs = meta.getTables(connection.getCatalog(), connection.getSchema(), name, null)) {
                while (rs.next()) {
                    // The name argument is a LIKE pattern ("_" matches anything), hence the exact comparison.
                    if (rs.getString("TABLE_NAME").equalsIgnoreCase(name)) {
                        return;
                    }
                }
            }
            for (Map.Entry<String, String> type : (mysql ? MYSQL : POSTGRESQL).entrySet()) {
                ddl = ddl.replace(type.getKey(), type.getValue());
            }
            execute(ddl);
        }

        void index(String table, String name, String columns) throws SQLException {
            if (!indexed(table, "INDEX_NAME", name)) {
                execute("CREATE INDEX " + name + " ON " + table + " (" + columns + ")");
            }
        }

        /** Skipped when any index, whatever its name, already starts with the column. */
        void foreignKeyIndex(String table, String column) throws SQLException {
            if (!indexed(table, "COLUMN_NAME", column)) {
                execute("CREATE INDEX " + table + "_" + column + "_index ON " + table + " (" + column + ")");
            }
        }

        /** Whether some index has {@code value} as its name or its leading column, depending on {@code attribute}. */
        private boolean indexed(String table, String attribute, String value) throws SQLException {
            DatabaseMetaData meta = connection.getMetaData();
            try (ResultSet rs = meta.getIndexInfo(connection.getCatalog(), connection.getSchema(), table, false, true)) {
                while (rs.next()) {
                    if (rs.getShort("ORDINAL_POSITION") == 1 && value.equalsIgnoreCase(rs.getString(attribute))) {
                        return true;
                    }
                }
            }
            return false;
        }

        private void execute(String sql) throws SQLException {
            try (Statement statement = connection.createStatement()) {
                statement.execute(sql);
            }
        }
    }
}
