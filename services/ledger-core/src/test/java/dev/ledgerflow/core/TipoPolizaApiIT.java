package dev.ledgerflow.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TipoPolizaApiIT extends ApiTest {

    private long empresa;
    private String url;

    @BeforeEach
    void createEmpresa() throws Exception {
        empresa = empresa();
        url = "/empresas/" + empresa + "/tipos-polizas";
    }

    @Test
    void tipoIsUniquePerEmpresa() throws Exception {
        long other = empresa();
        post(url, Map.of("tipo", "Dr")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.tipo").exists());
        post(url, Map.of("tipo", "Nm", "descripcion", "Nómina"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.descripcion").value("Nómina"));
        post("/empresas/" + other + "/tipos-polizas", Map.of("tipo", "Nm"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.descripcion").value(nullValue()));
    }

    @Test
    void lengthsAreValidated() throws Exception {
        post(url, Map.of("tipo", "x".repeat(21), "descripcion", "x".repeat(256)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.tipo").exists())
                .andExpect(jsonPath("$.fields.descripcion").exists());
        post(url, Map.of("tipo", "x".repeat(20), "descripcion", "x".repeat(255))).andExpect(status().isCreated());
    }

    @Test
    void updateKeepsItsOwnTipoAndOmittedDescripcion() throws Exception {
        String dr = url + "/" + tipo(empresa, "Dr");
        put(dr, Map.of("tipo", "Dr", "descripcion", "General")).andExpect(status().isOk());
        put(dr, Map.of("tipo", "DR2"))
                .andExpect(jsonPath("$.tipo").value("DR2"))
                .andExpect(jsonPath("$.descripcion").value("General"));
        put(dr, Map.of("tipo", "Ig")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.tipo").exists());
        get(dr).andExpect(jsonPath("$.tipo").value("DR2"));
    }

    @Test
    void typesOfAnotherEmpresaAreNotReachable() throws Exception {
        String ajeno = url + "/" + tipo(empresa(), "Dr");
        get(ajeno).andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("not_found"));
        put(ajeno, Map.of("tipo", "Z")).andExpect(status().isNotFound());
        delete(ajeno).andExpect(status().isNotFound());
        assertThat(count("tipos_polizas")).isEqualTo(6);
    }

    @Test
    void typeInUseCannotBeDeleted() throws Exception {
        asiento(empresa, "1101", "1102", "5");
        delete(url + "/" + tipo(empresa, "Dr"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("conflict"))
                .andExpect(jsonPath("$.message").value("No se puede eliminar: hay pólizas de este tipo."));
        delete(url + "/" + tipo(empresa, "Eg")).andExpect(status().isNoContent());
        assertThat(count("tipos_polizas")).isEqualTo(2);
        assertThat(count("contenedores_polizas")).isEqualTo(1);
    }
}
