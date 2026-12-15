package dev.ledgerflow.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** Reports over the rows of report-fixture.sql. */
class ReportsApiIT extends ApiTest {

    private static final String PERIOD = "desde=2026-01-01&hasta=2026-01-31";

    @Autowired
    DataSource dataSource;

    @BeforeEach
    void loadFixture() {
        new ResourceDatabasePopulator(new ClassPathResource("report-fixture.sql")).execute(dataSource);
    }

    private static MockHttpServletRequestBuilder authed(String url) {
        return MockMvcRequestBuilders.get(url).header("X-Service-Token", TOKEN);
    }

    @Nested
    class Balanza {

        @Test
        void sumsPeriodMovementsAndSaldoUpToHastaFromFinalizedPolizasOnly() throws Exception {
            mvc.perform(authed("/api/v1/empresas/1/balanza?" + PERIOD))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.empresa.id").value(1))
                    .andExpect(jsonPath("$.empresa.nombre").value("Acme"))
                    .andExpect(jsonPath("$.empresa.rfc").value("ACM010101AAA"))
                    .andExpect(jsonPath("$.desde").value("2026-01-01"))
                    .andExpect(jsonPath("$.hasta").value("2026-01-31"))
                    // only detalle accounts with period movements, ordered by numero; 2101/5101 have none in period
                    .andExpect(jsonPath("$.cuentas[*].numero").value(contains("1101", "1102", "4101")))
                    // Caja: cargo 100 (05/01); abonos 50.25 (31/01) + 10 (05/01); saldo adds 500 opening (2025),
                    // ignores the 999 draft and the February 70.
                    .andExpect(jsonPath("$.cuentas[0].id").value(11))
                    .andExpect(jsonPath("$.cuentas[0].nombre").value("Caja"))
                    .andExpect(jsonPath("$.cuentas[0].cargosPeriodo").value("100.00"))
                    .andExpect(jsonPath("$.cuentas[0].abonosPeriodo").value("60.25"))
                    .andExpect(jsonPath("$.cuentas[0].saldo").value("539.75"))
                    .andExpect(jsonPath("$.cuentas[1].cargosPeriodo").value("260.50"))
                    .andExpect(jsonPath("$.cuentas[1].abonosPeriodo").value("0.00"))
                    .andExpect(jsonPath("$.cuentas[1].saldo").value("260.50"))
                    .andExpect(jsonPath("$.cuentas[2].cargosPeriodo").value("0.00"))
                    .andExpect(jsonPath("$.cuentas[2].abonosPeriodo").value("300.25"))
                    .andExpect(jsonPath("$.cuentas[2].saldo").value("-300.25"))
                    .andExpect(jsonPath("$.totales.cargosPeriodo").value("360.50"))
                    .andExpect(jsonPath("$.totales.abonosPeriodo").value("360.50"))
                    .andExpect(jsonPath("$.totales.saldo").value("500.00"));
        }

        @Test
        void incluirSinMovimientosKeepsDetailAccountsWithoutPeriodMovements() throws Exception {
            mvc.perform(authed("/api/v1/empresas/1/balanza?" + PERIOD + "&incluirSinMovimientos=true"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.cuentas[*].numero").value(contains("1101", "1102", "2101", "4101", "5101")))
                    // Proveedores: no movement in January but opening balance from December
                    .andExpect(jsonPath("$.cuentas[2].cargosPeriodo").value("0.00"))
                    .andExpect(jsonPath("$.cuentas[2].abonosPeriodo").value("0.00"))
                    .andExpect(jsonPath("$.cuentas[2].saldo").value("-500.00"))
                    .andExpect(jsonPath("$.cuentas[4].saldo").value("0.00"))
                    .andExpect(jsonPath("$.totales.saldo").value("0.00"));
        }

        @Test
        void saldoIsCutAtHasta() throws Exception {
            // Up to 2026-02-01 the February póliza (Caja +70, Bancos -70) is included.
            mvc.perform(authed("/api/v1/empresas/1/balanza?desde=2026-02-01&hasta=2026-02-01"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.cuentas[*].numero").value(contains("1101", "1102")))
                    .andExpect(jsonPath("$.cuentas[0].cargosPeriodo").value("70.00"))
                    .andExpect(jsonPath("$.cuentas[0].saldo").value("609.75"))
                    .andExpect(jsonPath("$.cuentas[1].abonosPeriodo").value("70.00"))
                    .andExpect(jsonPath("$.cuentas[1].saldo").value("190.50"));

            // Before any movement: everything is zero.
            mvc.perform(authed("/api/v1/empresas/1/balanza?desde=2025-01-01&hasta=2025-12-14&incluirSinMovimientos=true"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.cuentas[0].saldo").value("0.00"))
                    .andExpect(jsonPath("$.totales.saldo").value("0.00"));
        }

        @Test
        void doesNotMixOtherEmpresas() throws Exception {
            mvc.perform(authed("/api/v1/empresas/2/balanza?" + PERIOD))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.cuentas[*].id").value(contains(20)))
                    .andExpect(jsonPath("$.cuentas[0].cargosPeriodo").value("1000.00"))
                    .andExpect(jsonPath("$.cuentas[0].saldo").value("0.00"));
        }
    }

    @Nested
    class Diario {

        @Test
        void listsFinalizedPolizasInRangeOrderedByFechaThenIdWithLinesOrderedById() throws Exception {
            mvc.perform(authed("/api/v1/empresas/1/diario?" + PERIOD))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.empresa.rfc").value("ACM010101AAA"))
                    .andExpect(jsonPath("$.polizas[*].id").value(contains(101, 105, 102)))
                    .andExpect(jsonPath("$.polizas[0].fecha").value("2026-01-05"))
                    .andExpect(jsonPath("$.polizas[0].tipo").value("Ig"))
                    .andExpect(jsonPath("$.polizas[0].tipoDescripcion").value("Ingresos"))
                    .andExpect(jsonPath("$.polizas[0].descripcion").value("Venta de contado"))
                    .andExpect(jsonPath("$.polizas[0].totalCargos").value("100.00"))
                    .andExpect(jsonPath("$.polizas[0].totalAbonos").value("100.00"))
                    .andExpect(jsonPath("$.polizas[0].lineas[*].cuentaNumero").value(contains("1101", "4101")))
                    .andExpect(jsonPath("$.polizas[0].lineas[0].cuentaNombre").value("Caja"))
                    .andExpect(jsonPath("$.polizas[0].lineas[0].descripcion").value("Cobro"))
                    .andExpect(jsonPath("$.polizas[0].lineas[0].cargo").value("100.00"))
                    .andExpect(jsonPath("$.polizas[0].lineas[0].abono").value("0.00"))
                    .andExpect(jsonPath("$.polizas[2].lineas[*].cuentaNumero").value(contains("1102", "1101", "4101")))
                    .andExpect(jsonPath("$.polizas[2].lineas[1].descripcion").value(nullValue()))
                    .andExpect(jsonPath("$.polizas[2].lineas[1].abono").value("50.25"))
                    .andExpect(jsonPath("$.totales.cargos").value("360.50"))
                    .andExpect(jsonPath("$.totales.abonos").value("360.50"));
        }

        @Test
        void emptyPeriodReturnsNoPolizasAndZeroTotals() throws Exception {
            mvc.perform(authed("/api/v1/empresas/1/diario?desde=2024-01-01&hasta=2024-12-31"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.polizas").isEmpty())
                    .andExpect(jsonPath("$.totales.cargos").value("0.00"))
                    .andExpect(jsonPath("$.totales.abonos").value("0.00"));
        }
    }

    @Nested
    class Pdf {

        @Test
        void balanzaPdf() throws Exception {
            byte[] body = mvc.perform(authed("/api/v1/empresas/1/balanza.pdf?" + PERIOD))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                    .andExpect(header().string("Content-Disposition",
                            "attachment; filename=\"balanza_1_2026-01-01_2026-01-31.pdf\""))
                    .andReturn().getResponse().getContentAsByteArray();
            assertThat(new String(body, 0, 5, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF-");
            assertThat(body.length).isGreaterThan(500);
        }

        @Test
        void diarioPdf() throws Exception {
            byte[] body = mvc.perform(authed("/api/v1/empresas/1/diario.pdf?" + PERIOD))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                    .andExpect(header().string("Content-Disposition",
                            "attachment; filename=\"libro_diario_1_2026-01-01_2026-01-31.pdf\""))
                    .andReturn().getResponse().getContentAsByteArray();
            assertThat(new String(body, 0, 5, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF-");
        }

        @Test
        void pdfErrorsAreStillJson() throws Exception {
            mvc.perform(authed("/api/v1/empresas/999/diario.pdf?" + PERIOD))
                    .andExpect(status().isNotFound())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.error").value("empresa_not_found"));
        }
    }

    @Nested
    class Errors {

        @Test
        void missingTokenIs401() throws Exception {
            mvc.perform(MockMvcRequestBuilders.get("/api/v1/empresas/1/balanza?" + PERIOD))
                    .andExpect(status().isUnauthorized())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.error").value("unauthorized"))
                    .andExpect(jsonPath("$.message").isNotEmpty());
        }

        @Test
        void wrongTokenIs401EvenForPdfAndUnknownPaths() throws Exception {
            mvc.perform(MockMvcRequestBuilders.get("/api/v1/empresas/1/balanza.pdf?" + PERIOD).header("X-Service-Token", "test-token-12"))
                    .andExpect(status().isUnauthorized());
            mvc.perform(MockMvcRequestBuilders.get("/api/v1/whatever").header("X-Service-Token", TOKEN + "x"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        void unknownEmpresaIs404() throws Exception {
            mvc.perform(authed("/api/v1/empresas/999/balanza?" + PERIOD))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error").value("empresa_not_found"))
                    .andExpect(jsonPath("$.message").isNotEmpty());
        }

        @Test
        void desdeAfterHastaIs400() throws Exception {
            mvc.perform(authed("/api/v1/empresas/1/balanza?desde=2026-02-01&hasta=2026-01-31"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("invalid_range"));
        }

        @Test
        void rangeLongerThan366DaysIs400ButExactly366IsAccepted() throws Exception {
            mvc.perform(authed("/api/v1/empresas/1/diario?desde=2024-01-01&hasta=2025-01-01"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("invalid_range"));
            // 2024 is a leap year: 366 days inclusive
            mvc.perform(authed("/api/v1/empresas/1/diario?desde=2024-01-01&hasta=2024-12-31"))
                    .andExpect(status().isOk());
        }

        @Test
        void invalidOrMissingDatesAre400() throws Exception {
            mvc.perform(authed("/api/v1/empresas/1/balanza?desde=2026-13-01&hasta=2026-01-31"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("invalid_parameter"));
            mvc.perform(authed("/api/v1/empresas/1/balanza?desde=01/01/2026&hasta=2026-01-31"))
                    .andExpect(status().isBadRequest());
            mvc.perform(authed("/api/v1/empresas/1/diario?desde=2026-01-01"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("invalid_range"));
        }

        @Test
        void yearsTheDatabasesCannotStoreAre400() throws Exception {
            mvc.perform(authed("/api/v1/empresas/1/diario?desde=0999-01-01&hasta=0999-01-31"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("invalid_range"));
        }

        @Test
        void nonNumericEmpresaIs400WithoutInternals() throws Exception {
            mvc.perform(authed("/api/v1/empresas/abc/balanza?" + PERIOD))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("invalid_parameter"))
                    .andExpect(jsonPath("$.trace").doesNotExist())
                    .andExpect(content().string(not(containsString("Exception"))));
        }
    }

    @Nested
    class Actuator {

        @Test
        void healthIsPublic() throws Exception {
            mvc.perform(MockMvcRequestBuilders.get("/actuator/health"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("UP"));
        }

        @Test
        void otherActuatorEndpointsAreNotExposed() throws Exception {
            mvc.perform(MockMvcRequestBuilders.get("/actuator/env")).andExpect(status().isNotFound());
            mvc.perform(MockMvcRequestBuilders.get("/actuator/beans")).andExpect(status().isNotFound());
        }
    }
}
