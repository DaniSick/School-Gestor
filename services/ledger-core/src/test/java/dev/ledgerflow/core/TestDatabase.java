package dev.ledgerflow.core;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;
import org.testcontainers.containers.JdbcDatabaseContainer;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * The database engine of this test run, chosen with {@code -Dtest.database=postgresql|mysql} (failsafe runs the suite
 * once per engine). One container per JVM, stopped when it exits so two engines are never alive together.
 */
final class TestDatabase {

    static final boolean MYSQL = "mysql".equals(System.getProperty("test.database"));
    static final String MAIN = "ledgerflow";

    private static final long MEGABYTE = 1024L * 1024;
    private static final JdbcDatabaseContainer<?> CONTAINER = start();

    private TestDatabase() {
    }

    private static JdbcDatabaseContainer<?> start() {
        JdbcDatabaseContainer<?> container = MYSQL
                ? new MySQLContainer("mysql:8.4").withUsername("root")
                        .withCommand("mysqld", "--innodb-buffer-pool-size=64M", "--performance-schema=OFF")
                : new PostgreSQLContainer("postgres:18-alpine");
        container.withDatabaseName(MAIN)
                .withPassword("secret")
                .withCreateContainerCmdModifier(cmd -> cmd.getHostConfig().withMemory((MYSQL ? 768 : 384) * MEGABYTE));
        container.start();
        Runtime.getRuntime().addShutdownHook(new Thread(container::stop));
        return container;
    }

    /** The DB_* variables the service reads in production. */
    static Map<String, Object> settings(String database) {
        Map<String, Object> settings = new LinkedHashMap<>();
        settings.put("DB_CONNECTION", MYSQL ? "mysql" : "pgsql");
        settings.put("DB_HOST", CONTAINER.getHost());
        settings.put("DB_PORT", CONTAINER.getFirstMappedPort());
        settings.put("DB_DATABASE", database);
        settings.put("DB_USERNAME", CONTAINER.getUsername());
        settings.put("DB_PASSWORD", CONTAINER.getPassword());
        return settings;
    }

    static Connection connect(String database) throws SQLException {
        String url = CONTAINER.getJdbcUrl().replace("/" + MAIN, "/" + database);
        return DriverManager.getConnection(url, CONTAINER.getUsername(), CONTAINER.getPassword());
    }

    static void create(String database) throws SQLException {
        try (Connection connection = connect(MAIN); Statement statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE " + database);
        }
    }
}
