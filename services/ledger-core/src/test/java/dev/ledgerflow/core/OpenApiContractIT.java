package dev.ledgerflow.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** The committed contract is exactly what the service publishes. Regenerate it with {@code -Dcontract.update=true}. */
class OpenApiContractIT extends ApiTest {

    private static final Path CONTRACT = Path.of("../../contracts/ledger-core.openapi.yaml");

    @Test
    void committedContractMatchesTheRunningService() throws Exception {
        String actual = mvc.perform(MockMvcRequestBuilders.get("/api/openapi.yaml").header("X-Service-Token", TOKEN))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        if (Boolean.getBoolean("contract.update")) {
            Files.writeString(CONTRACT, actual);
        }
        assertThat(CONTRACT).as("run with the whole repository checked out or mounted").exists();
        assertThat(actual).isEqualTo(Files.readString(CONTRACT));
    }
}
