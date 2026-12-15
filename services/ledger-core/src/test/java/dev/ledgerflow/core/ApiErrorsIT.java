package dev.ledgerflow.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@ExtendWith(OutputCaptureExtension.class)
class ApiErrorsIT extends ApiTest {

    @ParameterizedTest
    @CsvSource({
        "GET, /api/v1/empresas", "POST, /api/v1/empresas", "GET, /api/v1/empresas/options", "DELETE, /api/v1/empresas/1",
        "GET, /api/v1/empresas/1/cuentas", "PUT, /api/v1/empresas/1/cuentas/1", "POST, /api/v1/empresas/1/tipos-polizas",
        "POST, /api/v1/empresas/1/polizas", "POST, /api/v1/empresas/1/balances/recalculate", "GET, /api/v1/stats",
        "GET, /api/openapi", "GET, /api/openapi.yaml"})
    void everyEndpointRequiresTheServiceToken(String method, String path) throws Exception {
        mvc.perform(MockMvcRequestBuilders.request(HttpMethod.valueOf(method), path))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("unauthorized"))
                .andExpect(jsonPath("$.message").isNotEmpty());
        mvc.perform(MockMvcRequestBuilders.request(HttpMethod.valueOf(method), path).header("X-Service-Token", "wrong"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unreadableBodiesAre400And415() throws Exception {
        for (String body : new String[] {"{\"nombre\":", "[1]", "\"text\""}) {
            mvc.perform(MockMvcRequestBuilders.post("/api/v1/empresas").header("X-Service-Token", TOKEN)
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("invalid_body"))
                    .andExpect(content().string(not(containsString("Exception"))));
        }
        mvc.perform(MockMvcRequestBuilders.post("/api/v1/empresas").header("X-Service-Token", TOKEN)
                        .contentType(MediaType.APPLICATION_XML).content("<a/>"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.error").value("unsupported_media_type"));
    }

    @Test
    void unknownPathsAndMalformedParametersAreJsonErrors() throws Exception {
        get("/nope").andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("not_found"));
        get("/empresas/abc/polizas").andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("invalid_parameter"));
        get("/empresas?page=x").andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("invalid_parameter"));
    }

    @Test
    void unavailableResponseFormatIs406() throws Exception {
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/empresas").header("X-Service-Token", TOKEN).accept(MediaType.TEXT_HTML))
                .andExpect(status().isNotAcceptable())
                .andExpect(jsonPath("$.error").value("not_acceptable"));
    }

    @Test
    void writesAreAuditedWithTheActingUser(CapturedOutput output) throws Exception {
        mvc.perform(MockMvcRequestBuilders.post("/api/v1/empresas").header("X-Service-Token", TOKEN).header("X-User-Id", "42")
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(empresaPayload())))
                .andExpect(status().isCreated());
        assertThat(output.getOut()).containsPattern("\\[user=42].*action=empresa\\.create");

        mvc.perform(MockMvcRequestBuilders.post("/api/v1/empresas").header("X-Service-Token", TOKEN).header("X-User-Id", "7; forged")
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(empresaPayload())))
                .andExpect(status().isCreated());
        assertThat(output.getOut()).containsPattern("\\[user=-].*action=empresa\\.create").doesNotContain("forged");
    }
}
