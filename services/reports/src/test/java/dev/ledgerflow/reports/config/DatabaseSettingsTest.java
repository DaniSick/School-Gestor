package dev.ledgerflow.reports.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class DatabaseSettingsTest {

    @Test
    void mapsLaravelPgsqlToPostgresqlUrl() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("DB_CONNECTION", "pgsql")
                .withProperty("DB_HOST", "pgsql")
                .withProperty("DB_PORT", "5432")
                .withProperty("DB_DATABASE", "ledgerflow")
                .withProperty("DB_USERNAME", "sail")
                .withProperty("DB_PASSWORD", "secret");
        DatabaseSettings s = DatabaseSettings.from(env);
        assertThat(s.jdbcUrl()).isEqualTo("jdbc:postgresql://pgsql:5432/ledgerflow");
        assertThat(s.driverClassName()).isEqualTo("org.postgresql.Driver");
        assertThat(s.toString()).doesNotContain("secret");
    }

    @Test
    void mapsMysqlAndDefaultsPort() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("DB_CONNECTION", "mysql")
                .withProperty("DB_HOST", "mysql")
                .withProperty("DB_DATABASE", "ledgerflow");
        assertThat(DatabaseSettings.from(env).jdbcUrl()).isEqualTo("jdbc:mysql://mysql:3306/ledgerflow");
    }

    @Test
    void rejectsUnsupportedConnection() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("DB_CONNECTION", "sqlite")
                .withProperty("DB_HOST", "x")
                .withProperty("DB_DATABASE", "y");
        assertThatThrownBy(() -> DatabaseSettings.from(env)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sqlite");
    }
}
