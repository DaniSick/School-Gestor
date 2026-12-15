package dev.ledgerflow.core;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;

class StartupValidationTest {

    @Test
    void refusesToStartWithoutServiceToken() {
        assertThatThrownBy(() -> new SpringApplicationBuilder(LedgerCoreApplication.class)
                .web(WebApplicationType.NONE)
                .properties(
                        "LEDGER_CORE_TOKEN=",
                        "DB_CONNECTION=pgsql",
                        "DB_HOST=localhost",
                        "DB_DATABASE=unused",
                        "spring.flyway.enabled=false")
                .run()
                .close())
                .hasStackTraceContaining("serviceToken");
    }
}
