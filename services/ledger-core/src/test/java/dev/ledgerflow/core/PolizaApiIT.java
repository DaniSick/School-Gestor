package dev.ledgerflow.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PolizaApiIT extends ApiTest {

    private long empresa;
    private String url;

    @BeforeEach
    void createEmpresa() throws Exception {
        empresa = empresa();
        url = "/empresas/" + empresa + "/polizas";
    }

    private Map<String, Object> linea(String numero, Object cargo, Object abono) {
        return linea(empresa, numero, cargo, abono);
    }

    private Map<String, Object> poliza(Object... lineas) {
        return poliza(empresa, List.of(lineas));
    }

    @Test
    void postingUpdatesAccountsAndTheirAncestors() throws Exception {
        Map<String, Object> cargo = new java.util.HashMap<>(linea("1102", "1500.50", "0"));
        cargo.put("descripcion", "  Depósito  ");
        long id = id(post(url, poliza(cargo, linea("1101", 0, new BigDecimal("1500.5"))))
                .andExpect(status().isCreated()));

        get(url + "/" + id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fecha").value("2026-03-15"))
                .andExpect(jsonPath("$.descripcion").value("Depósito a bancos"))
                .andExpect(jsonPath("$.totalCargos").value("1500.50"))
                .andExpect(jsonPath("$.totalAbonos").value("1500.50"))
                .andExpect(jsonPath("$.finalizado").value(true))
                .andExpect(jsonPath("$.tipo.id").value(tipo(empresa, "Dr")))
                .andExpect(jsonPath("$.tipo.tipo").value("Dr"))
                .andExpect(jsonPath("$.tipo.descripcion").value("Diario"))
                .andExpect(jsonPath("$.lineas[*].cuenta.numero").value(contains("1102", "1101")))
                .andExpect(jsonPath("$.lineas[0].cuenta.id").value(cuenta(empresa, "1102")))
                .andExpect(jsonPath("$.lineas[0].cuenta.nombre").value("Bancos"))
                .andExpect(jsonPath("$.lineas[0].descripcion").value("Depósito"))
                .andExpect(jsonPath("$.lineas[0].cargo").value("1500.50"))
                .andExpect(jsonPath("$.lineas[0].abono").value("0.00"))
                .andExpect(jsonPath("$.lineas[1].descripcion").value(nullValue()));
        assertThat(saldo(empresa, "1102")).isEqualTo("1500.50/0.00");
        assertThat(saldo(empresa, "1101")).isEqualTo("0.00/1500.50");
        assertThat(saldo(empresa, "1100")).isEqualTo("1500.50/1500.50");
        assertThat(saldo(empresa, "1200")).isEqualTo("0.00/0.00");
    }

    @Test
    void aWriteGivesUpWhenTheEmpresaStaysLocked() throws Exception {
        Map<String, Object> body = poliza(linea("1102", "10", "0"), linea("1101", "0", "10"));
        try (Connection other = TestDatabase.connect(TestDatabase.MAIN); Statement statement = other.createStatement()) {
            other.setAutoCommit(false);
            statement.executeQuery("SELECT id FROM empresas WHERE id = " + empresa + " FOR UPDATE");

            assertTimeout(Duration.ofSeconds(12), () -> post(url, body)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.error").value("conflict")));
            other.rollback();
        }
        assertThat(count("contenedores_polizas")).isZero();

        post(url, body).andExpect(status().isCreated());
    }

    @Test
    void unbalancedEntriesAreRejected() throws Exception {
        post(url, poliza(linea("1102", "100", "0"), linea("1101", "0", "99.99")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields").value(aMapWithSize(1)))
                .andExpect(jsonPath("$.fields.lineas[0]").value("Los totales de cargos y abonos deben ser iguales."));
        assertThat(count("contenedores_polizas")).isZero();
        assertThat(saldo(empresa, "1102")).isEqualTo("0.00/0.00");
    }

    @Test
    void aLineHasExactlyOneSide() throws Exception {
        post(url, poliza(linea("1102", "100", "100"), linea("1101", "0", "0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields").value(aMapWithSize(2)))
                .andExpect(jsonPath("$.fields['lineas.0.cargo'][0]")
                        .value("Cada línea debe tener cargo o abono, no ambos."))
                .andExpect(jsonPath("$.fields['lineas.1.cargo']").value(hasSize(1)));
    }

    @Test
    void onlyDetailAccountsOfTheSameEmpresaCanBeUsed() throws Exception {
        long otra = empresa();
        post(url, poliza(linea(otra, "1101", "10", "0"), linea("1100", "0", "10")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields").value(aMapWithSize(2)))
                .andExpect(jsonPath("$.fields['lineas.0.cuenta_id'][0]")
                        .value("La cuenta debe ser de detalle y pertenecer a la empresa."))
                .andExpect(jsonPath("$.fields['lineas.1.cuenta_id']").exists());
    }

    @Test
    void journalTypeMustBelongToTheEmpresa() throws Exception {
        Map<String, Object> body = poliza(linea("1102", "10", "0"), linea("1101", "0", "10"));
        body.put("tipo_poliza_id", tipo(empresa(), "Dr"));
        post(url, body).andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.tipo_poliza_id").exists());
    }

    @Test
    void everyFormatProblemIsReportedAtOnce() throws Exception {
        Map<String, Object> body = poliza(
                Map.of("cuenta_id", "abc", "cargo", "10", "abono", "0"),
                linea("1101", "-1", "10.001"),
                Map.of("cuenta_id", cuenta(empresa, "1101"), "cargo", "x", "abono", "10000000000000", "descripcion", "x".repeat(501)),
                "not an object");
        body.put("tipo_poliza_id", "x");
        body.put("fecha", "15/03/2026");
        body.put("descripcion", " ");
        post(url, body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.tipo_poliza_id").exists())
                .andExpect(jsonPath("$.fields.fecha").exists())
                .andExpect(jsonPath("$.fields.descripcion").exists())
                .andExpect(jsonPath("$.fields['lineas.0.cuenta_id']").exists())
                .andExpect(jsonPath("$.fields['lineas.1.cargo']").exists())
                .andExpect(jsonPath("$.fields['lineas.1.abono']").exists())
                .andExpect(jsonPath("$.fields['lineas.2.cargo']").exists())
                .andExpect(jsonPath("$.fields['lineas.2.abono']").exists())
                .andExpect(jsonPath("$.fields['lineas.2.descripcion']").exists())
                .andExpect(jsonPath("$.fields['lineas.3.cuenta_id']").exists())
                .andExpect(jsonPath("$.fields['lineas.3.cargo']").exists())
                .andExpect(jsonPath("$.fields['lineas.3.abono']").exists())
                .andExpect(jsonPath("$.fields").value(aMapWithSize(12)));
        assertThat(count("contenedores_polizas")).isZero();
    }

    @Test
    void customMessagesOfTheForm() throws Exception {
        Map<String, Object> body = poliza(linea("1102", "10", "0"));
        body.remove("tipo_poliza_id");
        post(url, body)
                .andExpect(jsonPath("$.fields.tipo_poliza_id[0]").value("Debe seleccionar un tipo de póliza."))
                .andExpect(jsonPath("$.fields.lineas[0]")
                        .value("Una póliza necesita al menos dos líneas (cargo y abono)."));
    }

    @Test
    void lineCountIsLimitedTo500() throws Exception {
        List<Object> lineas = new ArrayList<>();
        lineas.addAll(Collections.nCopies(250, linea("1102", "0.01", "0")));
        lineas.addAll(Collections.nCopies(250, linea("1101", "0", "0.01")));
        post(url, poliza(lineas.toArray()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalCargos").value("2.50"))
                .andExpect(jsonPath("$.lineas").value(hasSize(500)));
        assertThat(saldo(empresa, "1100")).isEqualTo("2.50/2.50");

        lineas.add(linea("1101", "0", "0.01"));
        post(url, poliza(lineas.toArray())).andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.lineas").exists());
    }

    @Test
    void amountsBeyondTheColumnAreRefusedNotTruncated() throws Exception {
        String max = "9999999999999.99";
        post(url, poliza(linea("1102", max, "0"), linea("1102", "0.01", "0"),
                linea("1101", "0", max), linea("1101", "0", "0.01")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.lineas").exists());

        post(url, poliza(linea("1102", max, "0"), linea("1101", "0", max)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalCargos").value(max));
        // The accumulated balance would overflow decimal(15,2): nothing of the second entry is kept.
        post(url, poliza(linea("1102", "0.01", "0"), linea("1101", "0", "0.01")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("conflict"));
        assertThat(count("contenedores_polizas")).isEqualTo(1);
        assertThat(saldo(empresa, "1102")).isEqualTo(max + "/0.00");
    }

    @Test
    void editingReversesThePreviousBalances() throws Exception {
        long id = asiento(empresa, "1102", "1101", "100");
        Map<String, Object> body = poliza(linea("1201", "40", "0"), linea("1101", "0", "40"));
        body.put("tipo_poliza_id", tipo(empresa, "Ig"));
        body.put("descripcion", "Corregida");
        body.put("fecha", "2026-04-01");

        put(url + "/" + id, body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.tipo.tipo").value("Ig"))
                .andExpect(jsonPath("$.descripcion").value("Corregida"))
                .andExpect(jsonPath("$.fecha").value("2026-04-01"))
                .andExpect(jsonPath("$.totalCargos").value("40.00"))
                .andExpect(jsonPath("$.lineas").value(hasSize(2)));

        assertThat(saldo(empresa, "1102")).as("old debit reversed").isEqualTo("0.00/0.00");
        assertThat(saldo(empresa, "1101")).isEqualTo("0.00/40.00");
        assertThat(saldo(empresa, "1201")).isEqualTo("40.00/0.00");
        assertThat(saldo(empresa, "1200")).as("new parent").isEqualTo("40.00/0.00");
        assertThat(saldo(empresa, "1100")).as("old parent").isEqualTo("0.00/40.00");
        assertThat(count("lineas_polizas")).isEqualTo(2);
    }

    @Test
    void rejectedEditChangesNothing() throws Exception {
        long id = asiento(empresa, "1102", "1101", "100");
        put(url + "/" + id, poliza(linea("1201", "40", "0"), linea("1101", "0", "41"))).andExpect(status().isBadRequest());
        get(url + "/" + id).andExpect(jsonPath("$.totalCargos").value("100.00"));
        assertThat(saldo(empresa, "1102")).isEqualTo("100.00/0.00");
    }

    @Test
    void postedEntriesCannotBeDeleted() throws Exception {
        long id = asiento(empresa, "1102", "1101", "10");
        delete(url + "/" + id)
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.error").value("method_not_allowed"));
        assertThat(count("contenedores_polizas")).isEqualTo(1);
    }

    @Test
    void entriesOfAnotherEmpresaAreNotReachable() throws Exception {
        long id = asiento(empresa, "1102", "1101", "10");
        String ajena = "/empresas/" + empresa() + "/polizas/" + id;
        get(ajena).andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("not_found"));
        put(ajena, Map.of()).andExpect(status().isNotFound());
    }

    @Test
    void listIsNewestFirstAndPaged() throws Exception {
        long otra = empresa();
        asiento(otra, "1101", "1102", "1");
        long[] ids = new long[3];
        String[] fechas = {"2026-01-10", "2026-02-10", "2026-01-10"};
        for (int i = 0; i < 3; i++) {
            Map<String, Object> body = poliza(linea("1102", "1", "0"), linea("1101", "0", "1"));
            body.put("fecha", fechas[i]);
            ids[i] = id(post(url, body));
        }

        get(url)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id").value(contains((int) ids[1], (int) ids[2], (int) ids[0])))
                .andExpect(jsonPath("$.data[0].tipo.tipo").value("Dr"))
                .andExpect(jsonPath("$.data[0].totalCargos").value("1.00"))
                .andExpect(jsonPath("$.data[0].lineas").doesNotExist())
                .andExpect(jsonPath("$.total").value(3));
        get(url + "?page=2&size=2")
                .andExpect(jsonPath("$.data[*].id").value(contains((int) ids[0])))
                .andExpect(jsonPath("$.lastPage").value(2));
    }

    @Test
    void concurrentWritesKeepBalancesExact() throws Exception {
        long editada = asiento(empresa, "1102", "1101", "1");
        Map<String, Object> alta = poliza(linea("1101", "1", "0"), linea("1102", "0", "1"));
        Map<String, Object> edicion = poliza(linea("1102", "3", "0"), linea("1201", "0", "3"));

        List<Callable<Integer>> calls = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            calls.add(() -> post(url, alta).andReturn().getResponse().getStatus());
            calls.add(() -> put(url + "/" + editada, edicion).andReturn().getResponse().getStatus());
            calls.add(() -> post("/empresas/" + empresa + "/balances/recalculate", null).andReturn().getResponse().getStatus());
        }
        try (ExecutorService executor = Executors.newFixedThreadPool(6)) {
            for (Future<Integer> status : executor.invokeAll(calls)) {
                assertThat(status.get()).isBetween(200, 204);
            }
        }

        assertThat(saldo(empresa, "1101")).isEqualTo("8.00/0.00");
        assertThat(saldo(empresa, "1102")).isEqualTo("3.00/8.00");
        assertThat(saldo(empresa, "1100")).isEqualTo("11.00/8.00");
        assertThat(saldo(empresa, "1200")).isEqualTo("0.00/3.00");
    }
}
