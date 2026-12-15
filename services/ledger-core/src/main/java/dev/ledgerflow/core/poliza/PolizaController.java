package dev.ledgerflow.core.poliza;

import dev.ledgerflow.core.security.AuditLog;
import dev.ledgerflow.core.support.PageRequest;
import dev.ledgerflow.core.support.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** There is no DELETE on purpose: posted entries are corrected by editing. */
@RestController
@RequestMapping(value = "/api/v1/empresas/{empresaId}/polizas", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Pólizas", description = "Journal entries")
public class PolizaController {

    private final PolizaService service;
    private final AuditLog audit;

    public PolizaController(PolizaService service, AuditLog audit) {
        this.service = service;
        this.audit = audit;
    }

    @GetMapping
    @Operation(operationId = "listPolizas", summary = "List journal entries, newest fecha first, then newest id")
    public PageResponse<PolizaSummary> list(@PathVariable long empresaId,
                                            @RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        return service.page(empresaId, new PageRequest(page, size));
    }

    @GetMapping("/{polizaId}")
    @Operation(operationId = "getPoliza", summary = "Get a journal entry with its lines")
    public PolizaDetail get(@PathVariable long empresaId, @PathVariable long polizaId) {
        return service.get(empresaId, polizaId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createPoliza", summary = "Post a journal entry and roll its amounts up to the balances")
    public PolizaDetail create(
            @PathVariable long empresaId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(schema = @Schema(implementation = PolizaRequest.class)))
            @RequestBody(required = false) Map<String, Object> body) {
        PolizaDetail poliza = service.create(empresaId, body);
        audit.record("poliza.create", empresaId, poliza.id());
        return poliza;
    }

    @PutMapping("/{polizaId}")
    @Operation(operationId = "updatePoliza", summary = "Replace a journal entry, reversing its previous effect on balances")
    public PolizaDetail update(
            @PathVariable long empresaId,
            @PathVariable long polizaId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(schema = @Schema(implementation = PolizaRequest.class)))
            @RequestBody(required = false) Map<String, Object> body) {
        PolizaDetail poliza = service.update(empresaId, polizaId, body);
        audit.record("poliza.update", empresaId, polizaId);
        return poliza;
    }
}
