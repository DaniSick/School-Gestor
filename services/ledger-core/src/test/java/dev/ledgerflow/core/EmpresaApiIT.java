package dev.ledgerflow.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.Test;

class EmpresaApiIT extends ApiTest {

    private static Map<String, Object> with(String field, Object value) {
        Map<String, Object> payload = empresaPayload();
        payload.put(field, value);
        return payload;
    }

    @Test
    void creatingSeedsChartOfAccountsAndJournalTypes() throws Exception {
        long id = id(post("/empresas", with("rfc", "  acm010101ab1 "))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rfc").value("ACM010101AB1"))
                .andExpect(jsonPath("$.razonSocial").isNotEmpty())
                .andExpect(jsonPath("$.representanteLegal").value("Juan"))
                .andExpect(jsonPath("$.fechaCreacion").value("2020-01-01"))
                .andExpect(jsonPath("$.estatus").value(true)));

        get("/empresas/" + id + "/cuentas")
                .andExpect(jsonPath("$[*].numero").value(
                        contains("1100", "1101", "1102", "1200", "1201", "1202", "1300", "1301", "1302")))
                .andExpect(jsonPath("$[*].nombre").value(contains("Efectivo y Equivalentes", "Caja", "Bancos",
                        "Cuentas por Cobrar", "Clientes", "Documentos por Cobrar",
                        "Inventarios", "Materias Primas", "Productos Terminados")))
                .andExpect(jsonPath("$[*].tipo").value(contains("acumulativa", "detalle", "detalle",
                        "acumulativa", "detalle", "detalle", "acumulativa", "detalle", "detalle")))
                .andExpect(jsonPath("$[1].parentId").value(cuenta(id, "1100")))
                .andExpect(jsonPath("$[8].parentId").value(cuenta(id, "1300")));
        get("/empresas/" + id + "/tipos-polizas")
                .andExpect(jsonPath("$[*].tipo").value(contains("Dr", "Eg", "Ig")))
                .andExpect(jsonPath("$[*].descripcion").value(contains("Diario", "Egreso", "Ingreso")));
    }

    @Test
    void listIsPagedAndOrderedByNombre() throws Exception {
        for (String nombre : new String[] {"Beta", "Alfa", "Gamma"}) {
            post("/empresas", with("nombre", nombre)).andExpect(status().isCreated());
        }

        get("/empresas?page=1&size=2")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].nombre").value(contains("Alfa", "Beta")))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.lastPage").value(2));
        get("/empresas?page=2&size=2").andExpect(jsonPath("$.data[*].nombre").value(contains("Gamma")));
        get("/empresas?page=2147483647&size=100").andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
        get("/empresas/options")
                .andExpect(jsonPath("$[*].nombre").value(contains("Alfa", "Beta", "Gamma")))
                .andExpect(jsonPath("$[0]").value(aMapWithSize(2)));
    }

    @Test
    void listingsAndStatsOnlyIncludeTheRequestedEmpresas() throws Exception {
        long a = id(post("/empresas", with("nombre", "Alfa")));
        long b = id(post("/empresas", with("nombre", "Beta")));
        id(post("/empresas", with("nombre", "Gamma")));
        asiento(a, "1101", "1102", "10");
        String both = "?ids=" + b + "," + a + ",999999";

        get("/empresas" + both + "&size=1")
                .andExpect(jsonPath("$.data[*].nombre").value(contains("Alfa")))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.lastPage").value(2));
        get("/empresas/options" + both).andExpect(jsonPath("$[*].nombre").value(contains("Alfa", "Beta")));
        get("/stats" + both).andExpect(jsonPath("$.empresas").value(2)).andExpect(jsonPath("$.polizas").value(1));
        get("/stats?ids=" + b).andExpect(jsonPath("$.cuentas").value(9)).andExpect(jsonPath("$.polizas").value(0));

        // An empty list means none. It must never widen to every empresa.
        get("/empresas?ids=").andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty())
                .andExpect(jsonPath("$.total").value(0));
        get("/empresas/options?ids=").andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        get("/stats?ids=").andExpect(jsonPath("$.empresas").value(0)).andExpect(jsonPath("$.cuentas").value(0));
        get("/empresas?ids=x").andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("invalid_parameter"));
    }

    @Test
    void emptyListDefaultsToOnePageOfTwenty() throws Exception {
        get("/empresas")
                .andExpect(jsonPath("$.data").isEmpty())
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.lastPage").value(1));
    }

    @Test
    void pageAndSizeAreBounded() throws Exception {
        get("/empresas?page=0&size=101")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("validation_failed"))
                .andExpect(jsonPath("$.fields.page").value(hasSize(1)))
                .andExpect(jsonPath("$.fields.size").value(hasSize(1)));
        get("/empresas?size=0").andExpect(status().isBadRequest());
        get("/empresas?size=100").andExpect(status().isOk());
    }

    @Test
    void everyMissingFieldIsReportedUnderItsFormName() throws Exception {
        post("/empresas", Map.of())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("validation_failed"))
                .andExpect(jsonPath("$.message").value("Los datos proporcionados no son válidos."))
                .andExpect(jsonPath("$.fields").value(aMapWithSize(8)))
                .andExpect(jsonPath("$.fields.razon_social[0]").value("El campo razón social es obligatorio."))
                .andExpect(jsonPath("$.fields.nombre").exists())
                .andExpect(jsonPath("$.fields.rfc").exists())
                .andExpect(jsonPath("$.fields.direccion").exists())
                .andExpect(jsonPath("$.fields.telefono").exists())
                .andExpect(jsonPath("$.fields.email").exists())
                .andExpect(jsonPath("$.fields.representante_legal").exists())
                .andExpect(jsonPath("$.fields.fecha_creacion").exists());
        post("/empresas", null).andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.nombre").exists());
        assertThat(count("empresas")).isZero();
    }

    @Test
    void malformedValuesAreRejected() throws Exception {
        Map<String, Object> payload = empresaPayload();
        payload.put("nombre", "x".repeat(256));
        payload.put("rfc", "bad");
        payload.put("telefono", "5".repeat(31));
        payload.put("email", "not-an-email");
        payload.put("fecha_creacion", "2026-02-30");
        payload.put("estatus", "maybe");
        post("/empresas", payload)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields").value(aMapWithSize(6)))
                .andExpect(jsonPath("$.fields.rfc[0]").value("El formato del campo RFC no es válido."));
    }

    @Test
    void nombreAndRfcAreUnique() throws Exception {
        Map<String, Object> payload = with("rfc", "ACM010101AB1");
        post("/empresas", payload).andExpect(status().isCreated());

        payload.put("rfc", "acm010101ab1");
        post("/empresas", payload)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.nombre[0]").value("El valor del campo nombre ya está en uso."))
                .andExpect(jsonPath("$.fields.rfc[0]").value("El valor del campo RFC ya está en uso."));
    }

    @Test
    void updatingKeepsItsOwnUniqueValuesAndOmittedEstatus() throws Exception {
        Map<String, Object> payload = with("estatus", false);
        long id = id(post("/empresas", payload));
        long other = empresa();

        payload.remove("estatus");
        payload.put("telefono", "5551111111");
        put("/empresas/" + id, payload)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.telefono").value("5551111111"))
                .andExpect(jsonPath("$.estatus").value(false));
        get("/empresas/" + id).andExpect(jsonPath("$.telefono").value("5551111111"));
        put("/empresas/" + other, payload)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.rfc").exists());
    }

    @Test
    void deletingRemovesEverythingTheEmpresaOwns() throws Exception {
        long id = empresa();
        long other = empresa();
        asiento(id, "1101", "1102", "10");

        delete("/empresas/" + id).andExpect(status().isNoContent()).andExpect(content().string(""));

        get("/empresas/" + id).andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("not_found"));
        assertThat(count("lineas_polizas")).isZero();
        assertThat(count("cuentas")).isEqualTo(9);
        get("/empresas/" + other).andExpect(status().isOk());
    }

    @Test
    void unknownEmpresaIs404Everywhere() throws Exception {
        for (String path : new String[] {"", "/cuentas", "/cuentas/options", "/cuentas/1", "/tipos-polizas",
                "/tipos-polizas/1", "/polizas", "/polizas/1"}) {
            get("/empresas/999999" + path).andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("not_found"));
        }
        for (String path : new String[] {"/cuentas", "/tipos-polizas", "/polizas", "/balances/recalculate"}) {
            post("/empresas/999999" + path, Map.of()).andExpect(status().isNotFound());
        }
        put("/empresas/999999", Map.of()).andExpect(status().isNotFound());
        delete("/empresas/999999").andExpect(status().isNotFound());
    }

    @Test
    void statsCountEveryEmpresa() throws Exception {
        long id = empresa();
        empresa();
        asiento(id, "1101", "1102", "10");
        get("/stats")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.empresas").value(2))
                .andExpect(jsonPath("$.cuentas").value(18))
                .andExpect(jsonPath("$.polizas").value(1));
    }
}
