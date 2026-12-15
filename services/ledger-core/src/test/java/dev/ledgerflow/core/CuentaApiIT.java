package dev.ledgerflow.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CuentaApiIT extends ApiTest {

    private long empresa;
    private String url;

    @BeforeEach
    void createEmpresa() throws Exception {
        empresa = empresa();
        url = "/empresas/" + empresa + "/cuentas";
    }

    private String url(String numero) {
        return url + "/" + cuenta(empresa, numero);
    }

    private static Map<String, Object> payload(String numero, String tipo) {
        return new HashMap<>(Map.of("numero", numero, "nombre", "X", "tipo", tipo));
    }

    private static Map<String, Object> payload(String numero, String tipo, Object parentId) {
        Map<String, Object> payload = payload(numero, tipo);
        payload.put("parent_id", parentId);
        return payload;
    }

    @Test
    void numeroIsUniquePerEmpresaNotGlobally() throws Exception {
        long other = empresa();
        post(url, payload("1999", "detalle"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numero").value("1999"))
                .andExpect(jsonPath("$.parentId").value(nullValue()))
                .andExpect(jsonPath("$.cargo").value("0.00"))
                .andExpect(jsonPath("$.haber").value("0.00"));

        post("/empresas/" + other + "/cuentas", payload("1999", "detalle")).andExpect(status().isCreated());
        post(url, payload("1999", "detalle"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.numero[0]").value("El valor del campo número ya está en uso."));
    }

    @Test
    void parentMustBeASummaryAccountOfTheSameEmpresa() throws Exception {
        long other = empresa();
        for (Object parent : new Object[] {cuenta(other, "1100"), cuenta(empresa, "1101"), 999999, "abc"}) {
            post(url, payload("9", "detalle", parent))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fields").value(aMapWithSize(1)))
                    .andExpect(jsonPath("$.fields.parent_id").exists());
        }
        post(url, payload("9", "detalle", String.valueOf(cuenta(empresa, "1100"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parentId").value(cuenta(empresa, "1100")));
    }

    @Test
    void requiredFieldsAndTipoAreValidated() throws Exception {
        post(url, Map.of("tipo", "otra", "numero", "1".repeat(31)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields").value(aMapWithSize(3)))
                .andExpect(jsonPath("$.fields.numero").exists())
                .andExpect(jsonPath("$.fields.nombre").exists())
                .andExpect(jsonPath("$.fields.tipo").exists());
    }

    @Test
    void accountCannotDependOnItselfOrItsDescendants() throws Exception {
        long padre = cuenta(empresa, "1100");
        long hija = id(post(url, payload("1150", "acumulativa", padre)));
        long nieta = id(post(url, payload("1151", "acumulativa", hija)));

        for (long parent : new long[] {padre, hija, nieta}) {
            put(url + "/" + padre, payload("1100", "acumulativa", parent))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fields.parent_id[0]")
                            .value("Una cuenta no puede depender de sí misma ni de sus subcuentas."));
        }
    }

    @Test
    void accountsOfAnotherEmpresaAreNotReachable() throws Exception {
        long ajena = cuenta(empresa(), "1301");
        get(url + "/" + ajena).andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("not_found"));
        put(url + "/" + ajena, payload("1", "detalle")).andExpect(status().isNotFound());
        delete(url + "/" + ajena).andExpect(status().isNotFound());
        assertThat(count("cuentas")).isEqualTo(18);
    }

    @Test
    void branchesWithMovementsCannotBeDeleted() throws Exception {
        asiento(empresa, "1101", "1102", "10");
        for (String numero : new String[] {"1101", "1100"}) {
            delete(url(numero))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.error").value("conflict"))
                    .andExpect(jsonPath("$.message")
                            .value("No se puede eliminar: la cuenta o sus subcuentas tienen movimientos."))
                    .andExpect(jsonPath("$.fields").doesNotExist());
        }
        assertThat(count("cuentas")).isEqualTo(9);
    }

    @Test
    void unusedBranchIsDeletedWithItsSubAccounts() throws Exception {
        delete(url("1301")).andExpect(status().isNoContent());
        delete(url("1300")).andExpect(status().isNoContent());
        assertThat(count("cuentas")).isEqualTo(6);
    }

    @Test
    void reparentingMovesTheBalanceBetweenAncestors() throws Exception {
        asiento(empresa, "1102", "1301", "250");

        put(url("1102"), payload("1102", "detalle", cuenta(empresa, "1200")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cargo").value("250.00"));
        assertThat(saldo(empresa, "1100")).isEqualTo("0.00/0.00");
        assertThat(saldo(empresa, "1200")).isEqualTo("250.00/0.00");
        assertThat(saldo(empresa, "1102")).isEqualTo("250.00/0.00");

        put(url("1102"), payload("1102", "detalle", null)).andExpect(jsonPath("$.parentId").value(nullValue()));
        assertThat(saldo(empresa, "1200")).isEqualTo("0.00/0.00");
    }

    @Test
    void omittedParentIsKept() throws Exception {
        put(url("1102"), payload("1102-B", "detalle"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numero").value("1102-B"))
                .andExpect(jsonPath("$.parentId").value(cuenta(empresa, "1100")));
    }

    @Test
    void tipoCannotChangeWithMovementsOrChildren() throws Exception {
        put(url("1100"), payload("1100", "detalle"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Una cuenta con subcuentas debe ser acumulativa."));

        asiento(empresa, "1101", "1102", "10");
        put(url("1101"), payload("1101", "acumulativa"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("No se puede cambiar el tipo de una cuenta con movimientos."));
        get(url("1101")).andExpect(jsonPath("$.tipo").value("detalle"));

        put(url("1301"), payload("1301", "acumulativa")).andExpect(status().isOk());
    }

    @Test
    void optionsFilterByTipoAndExclude() throws Exception {
        get(url + "/options?tipo=acumulativa&exclude=" + cuenta(empresa, "1200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].numero").value(contains("1100", "1300")))
                .andExpect(jsonPath("$[0]").value(aMapWithSize(3)));
        get(url + "/options?tipo=detalle")
                .andExpect(jsonPath("$[*].numero").value(contains("1101", "1102", "1201", "1202", "1301", "1302")));
        get(url + "/options").andExpect(jsonPath("$.length()").value(9));
        get(url + "/options?tipo=x").andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.tipo").exists());
    }

    @Test
    void recalculateRepairsDriftedBalances() throws Exception {
        long other = empresa();
        asiento(other, "1101", "1102", "5");
        asiento(empresa, "1102", "1101", "75.25");
        jdbc.sql("UPDATE cuentas SET cargo = 999 WHERE numero IN ('1102', '1100', '1200')").update();

        post("/empresas/" + empresa + "/balances/recalculate", null).andExpect(status().isNoContent());

        assertThat(saldo(empresa, "1102")).isEqualTo("75.25/0.00");
        assertThat(saldo(empresa, "1101")).isEqualTo("0.00/75.25");
        assertThat(saldo(empresa, "1100")).isEqualTo("75.25/75.25");
        assertThat(saldo(empresa, "1200")).isEqualTo("0.00/0.00");
        assertThat(saldo(other, "1200")).as("other empresas are untouched").isEqualTo("999.00/0.00");
    }

    @Test
    void recalculateIgnoresEntriesThatAreNotFinalized() throws Exception {
        long id = asiento(empresa, "1102", "1101", "10");
        jdbc.sql("UPDATE contenedores_polizas SET finalizado = FALSE WHERE id = ?").params(id).update();
        post("/empresas/" + empresa + "/balances/recalculate", null).andExpect(status().isNoContent());
        assertThat(saldo(empresa, "1102")).isEqualTo("0.00/0.00");
    }
}
