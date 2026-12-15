package dev.ledgerflow.core;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

/** Base of the API tests: the whole application over a real database that is emptied before each test. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class ApiTest {

    static final String TOKEN = "test-token-123";

    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    JsonMapper json;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        TestDatabase.settings(TestDatabase.MAIN).forEach((name, value) -> registry.add(name, () -> value));
    }

    @BeforeEach
    void emptyDatabase() {
        jdbc.sql("DELETE FROM empresas").update(); // cascades to every accounting table
    }

    ResultActions call(HttpMethod method, String path, Object body) throws Exception {
        MockHttpServletRequestBuilder request = request(method, "/api/v1" + path).header("X-Service-Token", TOKEN);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(request);
    }

    ResultActions get(String path) throws Exception {
        return call(HttpMethod.GET, path, null);
    }

    ResultActions post(String path, Object body) throws Exception {
        return call(HttpMethod.POST, path, body);
    }

    ResultActions put(String path, Object body) throws Exception {
        return call(HttpMethod.PUT, path, body);
    }

    ResultActions delete(String path) throws Exception {
        return call(HttpMethod.DELETE, path, null);
    }

    static <T> T read(ResultActions result, String jsonPath) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8), jsonPath);
    }

    static long id(ResultActions result) throws Exception {
        return ((Number) read(result.andExpect(status().is2xxSuccessful()), "$.id")).longValue();
    }

    /** Valid empresa payload with unique nombre and rfc. */
    static Map<String, Object> empresaPayload() {
        int n = SEQUENCE.incrementAndGet();
        return new java.util.HashMap<>(Map.of(
                "nombre", "Empresa " + n,
                "razon_social", "Empresa " + n + " S.A. de C.V.",
                "rfc", String.format(Locale.ROOT, "EMP%06dAB1", n),
                "direccion", "Calle 1",
                "telefono", "5550000000",
                "email", "empresa@example.com",
                "representante_legal", "Juan",
                "fecha_creacion", "2020-01-01",
                "estatus", true));
    }

    /** Creates an empresa, which comes with the default chart (1100 > 1101, 1102...) and journal types. */
    long empresa() throws Exception {
        return id(post("/empresas", empresaPayload()));
    }

    long cuenta(long empresa, String numero) {
        return jdbc.sql("SELECT id FROM cuentas WHERE empresa_id = ? AND numero = ?").params(empresa, numero)
                .query(Long.class).single();
    }

    long tipo(long empresa, String tipo) {
        return jdbc.sql("SELECT id FROM tipos_polizas WHERE empresa_id = ? AND tipo = ?").params(empresa, tipo)
                .query(Long.class).single();
    }

    /** Stored balance as {@code "cargo/haber"}. */
    String saldo(long empresa, String numero) {
        return jdbc.sql("SELECT cargo, haber FROM cuentas WHERE empresa_id = ? AND numero = ?").params(empresa, numero)
                .query((rs, n) -> rs.getBigDecimal("cargo").toPlainString() + "/" + rs.getBigDecimal("haber").toPlainString())
                .single();
    }

    long count(String table) {
        return jdbc.sql("SELECT COUNT(*) FROM " + table).query(Long.class).single();
    }

    Map<String, Object> linea(long empresa, String numero, Object cargo, Object abono) {
        return Map.of("cuenta_id", cuenta(empresa, numero), "cargo", cargo, "abono", abono);
    }

    Map<String, Object> poliza(long empresa, List<?> lineas) {
        return new java.util.HashMap<>(Map.of(
                "tipo_poliza_id", tipo(empresa, "Dr"),
                "descripcion", "Depósito a bancos",
                "fecha", "2026-03-15",
                "lineas", lineas));
    }

    /** Posts a two-line entry. */
    long asiento(long empresa, String debe, String haber, String monto) throws Exception {
        return id(post("/empresas/" + empresa + "/polizas", poliza(empresa,
                List.of(linea(empresa, debe, monto, "0"), linea(empresa, haber, "0", monto)))));
    }
}
