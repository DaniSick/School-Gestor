package dev.ledgerflow.core.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Service settings. Binding fails (and the application refuses to start) when the service token is blank.
 *
 * @param serviceToken shared secret expected in the {@code X-Service-Token} header (env {@code LEDGER_CORE_TOKEN})
 * @param timezone     zone used for the "generated at" timestamp printed on PDFs
 */
@Validated
@ConfigurationProperties("ledger-core")
public record LedgerCoreProperties(@NotBlank String serviceToken, @NotNull ZoneId timezone) {

    @Override
    public String toString() {
        return "LedgerCoreProperties[serviceToken=***, timezone=" + timezone + "]";
    }
}
