package dev.ledgerflow.reports.web;

import dev.ledgerflow.reports.pdf.PdfRenderer;
import dev.ledgerflow.reports.report.BalanzaReport;
import dev.ledgerflow.reports.report.DateRange;
import dev.ledgerflow.reports.report.DiarioReport;
import dev.ledgerflow.reports.report.ReportService;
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
public class ReportController {

    private final ReportService service;
    private final PdfRenderer pdf;

    public ReportController(ReportService service, PdfRenderer pdf) {
        this.service = service;
        this.pdf = pdf;
    }

    @GetMapping(value = "/balanza", produces = MediaType.APPLICATION_JSON_VALUE)
    public BalanzaReport balanza(@PathVariable long empresaId,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                                 @RequestParam(defaultValue = "false") boolean incluirSinMovimientos) {
        return service.balanza(empresaId, new DateRange(desde, hasta), incluirSinMovimientos);
    }

    @GetMapping("/balanza.pdf")
    public ResponseEntity<byte[]> balanzaPdf(@PathVariable long empresaId,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                                             @RequestParam(defaultValue = "false") boolean incluirSinMovimientos) {
        DateRange range = new DateRange(desde, hasta);
        BalanzaReport report = service.balanza(empresaId, range, incluirSinMovimientos);
        return pdfResponse(pdf.balanza(report), "balanza", empresaId, range);
    }

    @GetMapping(value = "/diario", produces = MediaType.APPLICATION_JSON_VALUE)
    public DiarioReport diario(@PathVariable long empresaId,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return service.diario(empresaId, new DateRange(desde, hasta));
    }

    @GetMapping("/diario.pdf")
    public ResponseEntity<byte[]> diarioPdf(@PathVariable long empresaId,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        DateRange range = new DateRange(desde, hasta);
        DiarioReport report = service.diario(empresaId, range);
        return pdfResponse(pdf.diario(report), "libro_diario", empresaId, range);
    }

    private static ResponseEntity<byte[]> pdfResponse(byte[] body, String prefix, long empresaId, DateRange range) {
        String filename = prefix + "_" + empresaId + "_" + range.desde() + "_" + range.hasta() + ".pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .body(body);
    }
}
