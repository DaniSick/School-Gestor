package dev.ledgerflow.core.report.application.port.out;

import dev.ledgerflow.core.report.domain.Balanza;
import dev.ledgerflow.core.report.domain.Diario;

/** Turns reports into PDF documents. */
public interface ReportRenderer {

    byte[] balanza(Balanza report);

    byte[] diario(Diario report);
}
