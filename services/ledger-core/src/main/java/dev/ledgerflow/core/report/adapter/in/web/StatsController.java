package dev.ledgerflow.core.report.adapter.in.web;

import dev.ledgerflow.core.report.application.port.in.QueryReports;
import dev.ledgerflow.core.report.domain.Stats;
import dev.ledgerflow.core.shared.domain.EmpresaScope;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Dashboard", description = "Global counters")
public class StatsController {

    private final QueryReports reports;

    public StatsController(QueryReports reports) {
        this.reports = reports;
    }

    @GetMapping(value = "/api/v1/stats", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(operationId = "getStats", summary = "Number of companies, accounts and journal entries")
    public Stats stats(
            @Parameter(description = "Only these companies; empty for none, omitted for every one")
            @RequestParam(required = false) List<Long> ids) {
        return reports.stats(EmpresaScope.ofNullable(ids));
    }
}
