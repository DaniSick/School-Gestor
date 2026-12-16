package dev.ledgerflow.core.report.application;

import dev.ledgerflow.core.report.application.port.in.QueryReports;
import dev.ledgerflow.core.report.application.port.out.ReportRepository;
import dev.ledgerflow.core.report.domain.Balanza;
import dev.ledgerflow.core.report.domain.DateRange;
import dev.ledgerflow.core.report.domain.Diario;
import dev.ledgerflow.core.report.domain.ReportEmpresa;
import dev.ledgerflow.core.report.domain.Stats;
import dev.ledgerflow.core.shared.domain.EmpresaScope;
import dev.ledgerflow.core.shared.domain.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Statements of one report share a REPEATABLE READ read-only transaction, so they see a single snapshot. */
@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class ReportService implements QueryReports {

    private final ReportRepository repository;

    public ReportService(ReportRepository repository) {
        this.repository = repository;
    }

    @Override
    public Balanza balanza(long empresaId, DateRange periodo, boolean incluirSinMovimientos) {
        Balanza balanza = new Balanza(requireEmpresa(empresaId), periodo, repository.balanza(empresaId, periodo));
        return incluirSinMovimientos ? balanza : balanza.soloConMovimientos();
    }

    @Override
    public Diario diario(long empresaId, DateRange periodo) {
        return new Diario(requireEmpresa(empresaId), periodo, repository.diario(empresaId, periodo));
    }

    @Override
    public Stats stats(EmpresaScope scope) {
        return repository.stats(scope);
    }

    private ReportEmpresa requireEmpresa(long empresaId) {
        return repository.findEmpresa(empresaId).orElseThrow(
                () -> new NotFoundException("empresa_not_found", "Empresa " + empresaId + " no encontrada"));
    }
}
