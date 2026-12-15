package dev.ledgerflow.core.config;

import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.jdbc.support.SQLExceptionSubclassTranslator;
import org.springframework.jdbc.support.SQLExceptionTranslator;

/**
 * Builds the connection pool from Laravel's DB_* variables. Active whenever DB_CONNECTION is set;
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
        ds.setAutoCommit(true);
        ds.setMaximumPoolSize(env.getProperty("LEDGER_CORE_DB_POOL_SIZE", Integer.class, 10));
        ds.setConnectionTimeout(10_000);
        // Flyway is the first user of the pool and retries until the database is reachable (spring.flyway.connect-retries).
        ds.setInitializationFailTimeout(-1);
        // Give up on a busy row (409) well before the caller's timeout, so it always learns the outcome of a write.
        ds.setConnectionInitSql(settings.connection().equals("pgsql")
                ? "SET lock_timeout = '5s'" : "SET SESSION innodb_lock_wait_timeout = 5");
        // Send JDBC batches (journal lines, balances) in few round trips.
        ds.addDataSourceProperty(settings.connection().equals("pgsql") ? "reWriteBatchedInserts" : "rewriteBatchedStatements", "true");
        return ds;
    }

    /** Spring does not recognise PostgreSQL's lock_not_available (55P03) as it does MySQL's equivalent. */
    @Bean
    public SQLExceptionTranslator sqlExceptionTranslator() {
        SQLExceptionSubclassTranslator translator = new SQLExceptionSubclassTranslator();
        translator.setCustomTranslator((task, sql, e) -> "55P03".equals(e.getSQLState())
                ? new CannotAcquireLockException(task + "; lock timeout", e) : null);
        return translator;
    }
}
