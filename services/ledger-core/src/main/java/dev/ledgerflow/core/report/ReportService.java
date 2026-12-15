package dev.ledgerflow.core.report;

import dev.ledgerflow.core.support.Money;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Statements of one report share a REPEATABLE READ read-only transaction, so they see a single snapshot. */
@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class ReportService {

    private final ReportRepository repository;

    public ReportService(ReportRepository repository) {
        this.repository = repository;
    }

    /** Balanza de comprobación: 2 queries (empresa + aggregated accounts). */
    public BalanzaReport balanza(long empresaId, DateRange range, boolean incluirSinMovimientos) {
        Empresa empresa = requireEmpresa(empresaId);

        BigDecimal totalCargos = BigDecimal.ZERO;
        BigDecimal totalAbonos = BigDecimal.ZERO;
        BigDecimal totalSaldo = BigDecimal.ZERO;
        List<BalanzaReport.Cuenta> cuentas = new ArrayList<>();

        for (ReportRepository.BalanzaRow row : repository.balanza(empresaId, range)) {
            BigDecimal cargos = Money.nz(row.cargosPeriodo());
            BigDecimal abonos = Money.nz(row.abonosPeriodo());
            BigDecimal saldo = Money.nz(row.saldo());
            if (!incluirSinMovimientos && cargos.signum() == 0 && abonos.signum() == 0) {
                continue;
            }
            cuentas.add(new BalanzaReport.Cuenta(row.id(), row.numero(), row.nombre(),
                    Money.format(cargos), Money.format(abonos), Money.format(saldo)));
            totalCargos = totalCargos.add(cargos);
            totalAbonos = totalAbonos.add(abonos);
            totalSaldo = totalSaldo.add(saldo);
        }

        return new BalanzaReport(empresa, range.desde(), range.hasta(), List.copyOf(cuentas),
                new BalanzaReport.Totales(Money.format(totalCargos), Money.format(totalAbonos), Money.format(totalSaldo)));
    }

    /**
     * Libro diario: 3 queries (empresa, pólizas, all their lines). Totals are the sum of the
     * lines' cargo/abono amounts, i.e. the actual movements of the listed pólizas.
     */
    public DiarioReport diario(long empresaId, DateRange range) {
        Empresa empresa = requireEmpresa(empresaId);

        List<ReportRepository.PolizaRow> polizaRows = repository.polizas(empresaId, range);
        Map<Long, List<DiarioReport.Linea>> lineasPorPoliza = new LinkedHashMap<>();
        BigDecimal totalCargos = BigDecimal.ZERO;
        BigDecimal totalAbonos = BigDecimal.ZERO;

        for (ReportRepository.LineaRow row : repository.lineas(empresaId, range)) {
            BigDecimal cargo = Money.nz(row.cargo());
            BigDecimal abono = Money.nz(row.abono());
            lineasPorPoliza.computeIfAbsent(row.polizaId(), k -> new ArrayList<>())
                    .add(new DiarioReport.Linea(row.cuentaNumero(), row.cuentaNombre(), row.descripcion(),
                            Money.format(cargo), Money.format(abono)));
            totalCargos = totalCargos.add(cargo);
            totalAbonos = totalAbonos.add(abono);
        }

        List<DiarioReport.Poliza> polizas = polizaRows.stream()
                .map(p -> new DiarioReport.Poliza(p.id(), p.fecha(), p.tipo(), p.tipoDescripcion(), p.descripcion(),
                        Money.format(p.totalCargos()), Money.format(p.totalAbonos()),
                        List.copyOf(lineasPorPoliza.getOrDefault(p.id(), List.of()))))
                .toList();

        return new DiarioReport(empresa, range.desde(), range.hasta(), polizas,
                new DiarioReport.Totales(Money.format(totalCargos), Money.format(totalAbonos)));
    }

    private Empresa requireEmpresa(long empresaId) {
        return repository.findEmpresa(empresaId).orElseThrow(() -> new EmpresaNotFoundException(empresaId));
    }
}
