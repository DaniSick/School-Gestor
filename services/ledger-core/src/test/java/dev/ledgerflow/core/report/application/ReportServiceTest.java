package dev.ledgerflow.core.report.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ledgerflow.core.report.application.port.out.ReportRenderer;
import dev.ledgerflow.core.report.application.port.out.ReportRepository;
import dev.ledgerflow.core.report.domain.Balanza;
import dev.ledgerflow.core.report.domain.DateRange;
import dev.ledgerflow.core.report.domain.Diario;
import dev.ledgerflow.core.report.domain.ReportEmpresa;
import dev.ledgerflow.core.report.domain.Stats;
import dev.ledgerflow.core.shared.domain.EmpresaScope;
import dev.ledgerflow.core.shared.domain.NotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ReportServiceTest {

    private static final DateRange ENERO = new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31));

    /** One empresa (id 1) with an account that moved, one that only has a previous balance, and one entry. */
    private static final class FakeReports implements ReportRepository {

        @Override
        public Optional<ReportEmpresa> findEmpresa(long empresaId) {
            return empresaId == 1 ? Optional.of(new ReportEmpresa(1, "Acme", "ACM010101AB1")) : Optional.empty();
        }

        @Override
        public List<Balanza.Cuenta> balanza(long empresaId, DateRange periodo) {
            return List.of(
                    new Balanza.Cuenta(11, "1101", "Caja", new BigDecimal("10.10"), new BigDecimal("0.05"), new BigDecimal("500.00")),
                    new Balanza.Cuenta(12, "2101", "Proveedores", BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("-500.00")));
        }

        @Override
        public List<Diario.Poliza> diario(long empresaId, DateRange periodo) {
            return List.of(new Diario.Poliza(1, LocalDate.of(2026, 1, 5), "Dr", "Diario", "x", BigDecimal.TEN, BigDecimal.TEN, List.of(
                    new Diario.Linea("1101", "Caja", null, BigDecimal.TEN, BigDecimal.ZERO),
                    new Diario.Linea("2101", "Proveedores", null, BigDecimal.ZERO, BigDecimal.TEN))));
        }

        @Override
        public Stats stats(EmpresaScope scope) {
            return new Stats(1, 2, 3);
        }
    }

    private static final class FakeRenderer implements ReportRenderer {

        @Override
        public byte[] balanza(Balanza report) {
            return new byte[report.cuentas().size()];
        }

        @Override
        public byte[] diario(Diario report) {
            return new byte[10 + report.polizas().size()];
        }
    }

    private final ReportService reports = new ReportService(new FakeReports());
    private final ReportExportService exports = new ReportExportService(reports, new FakeRenderer());

    @Test
    void accountsWithoutMovementsAreOptionalAndExcludedFromTotals() {
        Balanza moved = reports.balanza(1, ENERO, false);
        assertThat(moved.cuentas()).extracting(Balanza.Cuenta::numero).containsExactly("1101");
        assertThat(moved.totalSaldo()).isEqualByComparingTo("500");
        assertThat(moved.totalCargos()).isEqualByComparingTo("10.10");
        assertThat(moved.totalAbonos()).isEqualByComparingTo("0.05");
        assertThat(reports.balanza(1, ENERO, true).totalSaldo()).isEqualByComparingTo("0");
    }

    @Test
    void diarioTotalsAddUpTheLines() {
        Diario diario = reports.diario(1, ENERO);
        assertThat(diario.totalCargos()).isEqualByComparingTo("10");
        assertThat(diario.totalAbonos()).isEqualByComparingTo("10");
        assertThat(reports.stats(EmpresaScope.every())).isEqualTo(new Stats(1, 2, 3));
    }

    @Test
    void exportsRenderTheSameReports() {
        assertThat(exports.balanza(1, ENERO, false)).hasSize(1);
        assertThat(exports.balanza(1, ENERO, true)).hasSize(2);
        assertThat(exports.diario(1, ENERO)).hasSize(11);
    }

    @Test
    void unknownEmpresaHasItsOwnCode() {
        assertThatThrownBy(() -> exports.diario(2, ENERO)).isInstanceOfSatisfying(NotFoundException.class,
                e -> assertThat(e.code()).isEqualTo("empresa_not_found"));
    }
}
