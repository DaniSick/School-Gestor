package dev.ledgerflow.reports.config;

import java.util.Locale;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;

/**
 * Database coordinates expressed with the same environment variables Laravel uses
 * ({@code DB_CONNECTION}, {@code DB_HOST}, {@code DB_PORT}, {@code DB_DATABASE}, {@code DB_USERNAME}, {@code DB_PASSWORD}).
 */
public record DatabaseSettings(String connection, String host, Integer port, String database, String username, String password) {

    public DatabaseSettings {
        if (!StringUtils.hasText(connection)) {
            throw new IllegalStateException("DB_CONNECTION is required (pgsql|mysql)");
        }
        connection = connection.trim().toLowerCase(Locale.ROOT);
        if (!connection.equals("pgsql") && !connection.equals("mysql")) {
            throw new IllegalStateException("Unsupported DB_CONNECTION '" + connection + "' (expected pgsql or mysql)");
        }
        if (!StringUtils.hasText(host)) {
            throw new IllegalStateException("DB_HOST is required");
        }
        if (!StringUtils.hasText(database)) {
            throw new IllegalStateException("DB_DATABASE is required");
        }
        if (port == null) {
            port = connection.equals("pgsql") ? 5432 : 3306;
        }
    }

    public static DatabaseSettings from(Environment env) {
        String rawPort = env.getProperty("DB_PORT");
        Integer port = null;
        if (StringUtils.hasText(rawPort)) {
            try {
                port = Integer.valueOf(rawPort.trim());
            } catch (NumberFormatException e) {
                throw new IllegalStateException("DB_PORT must be numeric", e);
            }
        }
        return new DatabaseSettings(
                env.getProperty("DB_CONNECTION"),
                env.getProperty("DB_HOST"),
                port,
                env.getProperty("DB_DATABASE"),
                env.getProperty("DB_USERNAME"),
                env.getProperty("DB_PASSWORD"));
    }

    public String jdbcUrl() {
        String scheme = connection.equals("pgsql") ? "postgresql" : "mysql";
        return "jdbc:" + scheme + "://" + host.trim() + ":" + port + "/" + database.trim();
    }

    public String driverClassName() {
        return connection.equals("pgsql") ? "org.postgresql.Driver" : "com.mysql.cj.jdbc.Driver";
    }

    @Override
    public String toString() {
        return "DatabaseSettings[url=" + jdbcUrl() + ", username=" + username + ", password=***]";
    }
}
