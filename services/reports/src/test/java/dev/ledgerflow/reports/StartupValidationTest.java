package dev.ledgerflow.reports;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;

class StartupValidationTest {

    @Test
    void refusesToStartWithoutServiceToken() {
        assertThatThrownBy(() -> new SpringApplicationBuilder(ReportsApplication.class)
                .web(WebApplicationType.NONE)
                .properties(
                        "reports.service-token=",
                        "spring.datasource.url=jdbc:h2:mem:startup;MODE=PostgreSQL",
                        "spring.sql.init.mode=never")
                .run()
                .close())
                .hasStackTraceContaining("serviceToken");
    }
}
