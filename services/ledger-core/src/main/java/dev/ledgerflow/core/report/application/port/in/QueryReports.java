package dev.ledgerflow.core.report.application.port.in;

import dev.ledgerflow.core.report.domain.Balanza;
import dev.ledgerflow.core.report.domain.DateRange;
import dev.ledgerflow.core.report.domain.Diario;
import dev.ledgerflow.core.report.domain.Stats;
import dev.ledgerflow.core.shared.domain.EmpresaScope;

public interface QueryReports {

    /** @param incluirSinMovimientos keep the detail accounts without movements in the period */
    Balanza balanza(long empresaId, DateRange periodo, boolean incluirSinMovimientos);

    Diario diario(long empresaId, DateRange periodo);

    Stats stats(EmpresaScope scope);
}
