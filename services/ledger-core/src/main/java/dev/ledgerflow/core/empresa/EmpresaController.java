package dev.ledgerflow.core.empresa;

import dev.ledgerflow.core.security.AuditLog;
import dev.ledgerflow.core.support.PageRequest;
import dev.ledgerflow.core.support.PageResponse;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = "/api/v1/empresas", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Empresas", description = "Companies")
public class EmpresaController {

    private final EmpresaService service;
    private final AuditLog audit;

    public EmpresaController(EmpresaService service, AuditLog audit) {
        this.service = service;
        this.audit = audit;
    }

    @GetMapping
    @Operation(operationId = "listEmpresas", summary = "List companies ordered by nombre")
    public PageResponse<EmpresaView> list(@RequestParam(defaultValue = "1") int page,
                                          @RequestParam(defaultValue = "20") int size) {
        return service.page(new PageRequest(page, size));
    }

    @GetMapping("/options")
    @Operation(operationId = "listEmpresaOptions", summary = "Every company as id and nombre, ordered by nombre")
    public List<EmpresaOption> options() {
        return service.options();
    }

    @GetMapping("/{empresaId}")
    @Operation(operationId = "getEmpresa", summary = "Get a company")
    public EmpresaView get(@PathVariable long empresaId) {
        return service.get(empresaId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createEmpresa",
            summary = "Create a company with the default chart of accounts and journal types")
    public EmpresaView create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(schema = @Schema(implementation = EmpresaRequest.class)))
            @RequestBody(required = false) Map<String, Object> body) {
        EmpresaView empresa = service.create(body);
        audit.record("empresa.create", empresa.id(), empresa.id());
        return empresa;
    }

    @PutMapping("/{empresaId}")
    @Operation(operationId = "updateEmpresa", summary = "Update a company")
    public EmpresaView update(
            @PathVariable long empresaId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(schema = @Schema(implementation = EmpresaRequest.class)))
            @RequestBody(required = false) Map<String, Object> body) {
        EmpresaView empresa = service.update(empresaId, body);
        audit.record("empresa.update", empresaId, empresaId);
        return empresa;
    }

    @DeleteMapping("/{empresaId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "deleteEmpresa", summary = "Delete a company and everything it owns")
    public void delete(@PathVariable long empresaId) {
        service.delete(empresaId);
        audit.record("empresa.delete", empresaId, empresaId);
    }
}
