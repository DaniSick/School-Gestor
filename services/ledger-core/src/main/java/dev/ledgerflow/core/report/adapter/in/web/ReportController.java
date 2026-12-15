package dev.ledgerflow.core.report.adapter.in.web;

import dev.ledgerflow.core.report.application.port.in.ExportReports;
import dev.ledgerflow.core.report.application.port.in.QueryReports;
import dev.ledgerflow.core.report.domain.DateRange;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/empresas/{empresaId}")
@Tag(name = "Reportes", description = "Reports over finalized journal entries, up to 366 days")
public class ReportController {

    // desde and hasta are mandatory, but DateRange reports their absence, with the same code as any other bad period.

    private final QueryReports reports;
    private final ExportReports exports;

    public ReportController(QueryReports reports, ExportReports exports) {
        this.reports = reports;
        this.exports = exports;
    }

    @GetMapping(value = "/balanza", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(operationId = "getBalanza", summary = "Trial balance")
    public BalanzaReport balanza(@PathVariable long empresaId,
                                 @Parameter(required = true) @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                 @Parameter(required = true) @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                                 @RequestParam(defaultValue = "false") boolean incluirSinMovimientos) {
        return BalanzaReport.of(reports.balanza(empresaId, new DateRange(desde, hasta), incluirSinMovimientos));
    }

    @GetMapping("/balanza.pdf")
    @Operation(operationId = "getBalanzaPdf", summary = "Trial balance as PDF")
    @ApiResponse(responseCode = "200", content = @Content(mediaType = MediaType.APPLICATION_PDF_VALUE,
            schema = @Schema(type = "string", format = "binary")))
    public ResponseEntity<byte[]> balanzaPdf(@PathVariable long empresaId,
                                             @Parameter(required = true) @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                             @Parameter(required = true) @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                                             @RequestParam(defaultValue = "false") boolean incluirSinMovimientos) {
        DateRange range = new DateRange(desde, hasta);
        return pdfResponse(exports.balanza(empresaId, range, incluirSinMovimientos), "balanza", empresaId, range);
    }

    @GetMapping(value = "/diario", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(operationId = "getDiario", summary = "General journal")
    public DiarioReport diario(@PathVariable long empresaId,
                               @Parameter(required = true) @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                               @Parameter(required = true) @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return DiarioReport.of(reports.diario(empresaId, new DateRange(desde, hasta)));
    }

    @GetMapping("/diario.pdf")
    @Operation(operationId = "getDiarioPdf", summary = "General journal as PDF")
    @ApiResponse(responseCode = "200", content = @Content(mediaType = MediaType.APPLICATION_PDF_VALUE,
            schema = @Schema(type = "string", format = "binary")))
    public ResponseEntity<byte[]> diarioPdf(@PathVariable long empresaId,
                                            @Parameter(required = true) @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                            @Parameter(required = true) @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        DateRange range = new DateRange(desde, hasta);
        return pdfResponse(exports.diario(empresaId, range), "libro_diario", empresaId, range);
    }

    private static ResponseEntity<byte[]> pdfResponse(byte[] body, String prefix, long empresaId, DateRange range) {
        String filename = prefix + "_" + empresaId + "_" + range.desde() + "_" + range.hasta() + ".pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .body(body);
    }
}
