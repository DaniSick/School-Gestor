package dev.ledgerflow.core.report.application.port.in;

import dev.ledgerflow.core.report.domain.DateRange;

/** Reports as printable documents (PDF). */
public interface ExportReports {

    byte[] balanza(long empresaId, DateRange periodo, boolean incluirSinMovimientos);

    byte[] diario(long empresaId, DateRange periodo);
}
