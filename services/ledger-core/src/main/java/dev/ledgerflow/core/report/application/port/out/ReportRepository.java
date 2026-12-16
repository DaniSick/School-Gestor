package dev.ledgerflow.core.report.application.port.out;

import dev.ledgerflow.core.report.domain.Balanza;
import dev.ledgerflow.core.report.domain.DateRange;
import dev.ledgerflow.core.report.domain.Diario;
import dev.ledgerflow.core.report.domain.ReportEmpresa;
import dev.ledgerflow.core.report.domain.Stats;
import dev.ledgerflow.core.shared.domain.EmpresaScope;
import java.util.List;
import java.util.Optional;

public interface ReportRepository {

    Optional<ReportEmpresa> findEmpresa(long empresaId);

    /** Every detail account ordered by numero, with amounts from finalized entries only. */
    List<Balanza.Cuenta> balanza(long empresaId, DateRange periodo);

    /** Finalized entries ordered by fecha and id, with their lines ordered by id. */
    List<Diario.Poliza> diario(long empresaId, DateRange periodo);

    Stats stats(EmpresaScope scope);
}
