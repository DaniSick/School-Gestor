package dev.ledgerflow.core.report.application;

import dev.ledgerflow.core.report.application.port.in.ExportReports;
import dev.ledgerflow.core.report.application.port.in.QueryReports;
import dev.ledgerflow.core.report.application.port.out.ReportRenderer;
import dev.ledgerflow.core.report.domain.DateRange;
import org.springframework.stereotype.Service;

/** Separate from {@link ReportService} so rendering happens after its transaction, without holding a connection. */
@Service
public class ReportExportService implements ExportReports {

    private final QueryReports reports;
    private final ReportRenderer renderer;

    public ReportExportService(QueryReports reports, ReportRenderer renderer) {
        this.reports = reports;
        this.renderer = renderer;
    }

    @Override
    public byte[] balanza(long empresaId, DateRange periodo, boolean incluirSinMovimientos) {
        return renderer.balanza(reports.balanza(empresaId, periodo, incluirSinMovimientos));
    }

    @Override
    public byte[] diario(long empresaId, DateRange periodo) {
        return renderer.diario(reports.diario(empresaId, periodo));
    }
}
