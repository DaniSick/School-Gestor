package dev.ledgerflow.core.tipopoliza;

import dev.ledgerflow.core.security.AuditLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = "/api/v1/empresas/{empresaId}/tipos-polizas", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Tipos de póliza", description = "Journal types")
public class TipoPolizaController {

    private final TipoPolizaService service;
    private final AuditLog audit;

    public TipoPolizaController(TipoPolizaService service, AuditLog audit) {
        this.service = service;
        this.audit = audit;
    }

    @GetMapping
    @Operation(operationId = "listTiposPoliza", summary = "Journal types ordered by tipo")
    public List<TipoPolizaView> list(@PathVariable long empresaId) {
        return service.list(empresaId);
    }

    @GetMapping("/{tipoPolizaId}")
    @Operation(operationId = "getTipoPoliza", summary = "Get a journal type")
    public TipoPolizaView get(@PathVariable long empresaId, @PathVariable long tipoPolizaId) {
        return service.get(empresaId, tipoPolizaId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createTipoPoliza", summary = "Create a journal type")
    public TipoPolizaView create(
            @PathVariable long empresaId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(schema = @Schema(implementation = TipoPolizaRequest.class)))
            @RequestBody(required = false) Map<String, Object> body) {
        TipoPolizaView tipo = service.create(empresaId, body);
        audit.record("tipo_poliza.create", empresaId, tipo.id());
        return tipo;
    }

    @PutMapping("/{tipoPolizaId}")
    @Operation(operationId = "updateTipoPoliza", summary = "Update a journal type")
    public TipoPolizaView update(
            @PathVariable long empresaId,
            @PathVariable long tipoPolizaId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(schema = @Schema(implementation = TipoPolizaRequest.class)))
            @RequestBody(required = false) Map<String, Object> body) {
        TipoPolizaView tipo = service.update(empresaId, tipoPolizaId, body);
        audit.record("tipo_poliza.update", empresaId, tipoPolizaId);
        return tipo;
    }

    @DeleteMapping("/{tipoPolizaId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "deleteTipoPoliza", summary = "Delete a journal type",
            description = "409 while any journal entry uses it.")
    public void delete(@PathVariable long empresaId, @PathVariable long tipoPolizaId) {
        service.delete(empresaId, tipoPolizaId);
        audit.record("tipo_poliza.delete", empresaId, tipoPolizaId);
    }
}
