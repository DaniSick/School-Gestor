package dev.ledgerflow.core.empresa.adapter.in.web;

import dev.ledgerflow.core.empresa.application.port.in.ManageEmpresas;
import dev.ledgerflow.core.empresa.domain.EmpresaOption;
import dev.ledgerflow.core.shared.adapter.in.web.PageResponse;
import dev.ledgerflow.core.shared.domain.EmpresaScope;
import dev.ledgerflow.core.shared.domain.PageRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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

    private final ManageEmpresas empresas;

    public EmpresaController(ManageEmpresas empresas) {
        this.empresas = empresas;
    }

    @GetMapping
    @Operation(operationId = "listEmpresas", summary = "List companies ordered by nombre")
    public PageResponse<EmpresaView> list(@RequestParam(defaultValue = "1") int page,
                                          @RequestParam(defaultValue = "20") int size,
                                          @Parameter(description = "Only these companies; empty for none, omitted for every one")
                                          @RequestParam(required = false) List<Long> ids) {
        PageRequest request = new PageRequest(page, size);
        return PageResponse.of(empresas.page(EmpresaScope.ofNullable(ids), request), request, EmpresaView::of);
    }

    @GetMapping("/options")
    @Operation(operationId = "listEmpresaOptions", summary = "Companies as id and nombre, ordered by nombre")
    public List<EmpresaOption> options(
            @Parameter(description = "Only these companies; empty for none, omitted for every one")
            @RequestParam(required = false) List<Long> ids) {
        return empresas.options(EmpresaScope.ofNullable(ids));
    }

    @GetMapping("/{empresaId}")
    @Operation(operationId = "getEmpresa", summary = "Get a company")
    public EmpresaView get(@PathVariable long empresaId) {
        return EmpresaView.of(empresas.get(empresaId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createEmpresa",
            summary = "Create a company with the default chart of accounts and journal types")
    public EmpresaView create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(schema = @Schema(implementation = EmpresaRequest.class)))
            @RequestBody(required = false) Map<String, Object> body) {
        return EmpresaView.of(empresas.create(EmpresaRequest.read(body)));
    }

    @PutMapping("/{empresaId}")
    @Operation(operationId = "updateEmpresa", summary = "Update a company")
    public EmpresaView update(
            @PathVariable long empresaId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(schema = @Schema(implementation = EmpresaRequest.class)))
            @RequestBody(required = false) Map<String, Object> body) {
        return EmpresaView.of(empresas.update(empresaId, EmpresaRequest.read(body)));
    }

    @DeleteMapping("/{empresaId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "deleteEmpresa", summary = "Delete a company and everything it owns")
    public void delete(@PathVariable long empresaId) {
        empresas.delete(empresaId);
    }
}
