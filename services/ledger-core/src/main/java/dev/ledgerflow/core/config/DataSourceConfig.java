package dev.ledgerflow.core.config;

import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * Builds the (read-only) connection pool from Laravel's DB_* variables. Active whenever DB_CONNECTION is set;
 * otherwise Spring Boot's regular {@code spring.datasource.*} auto-configuration applies (used by tests).
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "DB_CONNECTION")
public class DataSourceConfig {

    @Bean
    public DataSource dataSource(Environment env) {
        DatabaseSettings settings = DatabaseSettings.from(env);
        HikariDataSource ds = new HikariDataSource();
        ds.setPoolName("ledger-core");
        ds.setJdbcUrl(settings.jdbcUrl());
        ds.setDriverClassName(settings.driverClassName());
        ds.setUsername(settings.username());
        ds.setPassword(settings.password());
        ds.setReadOnly(true);
        ds.setAutoCommit(true);
        ds.setMaximumPoolSize(env.getProperty("LEDGER_CORE_DB_POOL_SIZE", Integer.class, 5));
        ds.setConnectionTimeout(10_000);
        // Do not fail startup when the database is not reachable yet; health reports it instead.
        ds.setInitializationFailTimeout(-1);
        return ds;
    }
}
