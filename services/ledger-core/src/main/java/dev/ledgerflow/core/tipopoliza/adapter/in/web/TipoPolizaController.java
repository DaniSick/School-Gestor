package dev.ledgerflow.core.tipopoliza.adapter.in.web;

import dev.ledgerflow.core.tipopoliza.application.port.in.ManageTiposPoliza;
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

    private final ManageTiposPoliza tipos;

    public TipoPolizaController(ManageTiposPoliza tipos) {
        this.tipos = tipos;
    }

    @GetMapping
    @Operation(operationId = "listTiposPoliza", summary = "Journal types ordered by tipo")
    public List<TipoPolizaView> list(@PathVariable long empresaId) {
        return tipos.list(empresaId).stream().map(TipoPolizaView::of).toList();
    }

    @GetMapping("/{tipoPolizaId}")
    @Operation(operationId = "getTipoPoliza", summary = "Get a journal type")
    public TipoPolizaView get(@PathVariable long empresaId, @PathVariable long tipoPolizaId) {
        return TipoPolizaView.of(tipos.get(empresaId, tipoPolizaId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createTipoPoliza", summary = "Create a journal type")
    public TipoPolizaView create(
            @PathVariable long empresaId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(schema = @Schema(implementation = TipoPolizaRequest.class)))
            @RequestBody(required = false) Map<String, Object> body) {
        return TipoPolizaView.of(tipos.create(empresaId, TipoPolizaRequest.read(body)));
    }

    @PutMapping("/{tipoPolizaId}")
    @Operation(operationId = "updateTipoPoliza", summary = "Update a journal type")
    public TipoPolizaView update(
            @PathVariable long empresaId,
            @PathVariable long tipoPolizaId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(schema = @Schema(implementation = TipoPolizaRequest.class)))
            @RequestBody(required = false) Map<String, Object> body) {
        return TipoPolizaView.of(tipos.update(empresaId, tipoPolizaId, TipoPolizaRequest.read(body)));
    }

    @DeleteMapping("/{tipoPolizaId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "deleteTipoPoliza", summary = "Delete a journal type",
            description = "409 while any journal entry uses it.")
    public void delete(@PathVariable long empresaId, @PathVariable long tipoPolizaId) {
        tipos.delete(empresaId, tipoPolizaId);
    }
}
