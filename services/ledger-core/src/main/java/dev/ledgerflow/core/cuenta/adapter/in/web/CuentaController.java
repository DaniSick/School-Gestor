package dev.ledgerflow.core.cuenta.adapter.in.web;

import dev.ledgerflow.core.cuenta.application.port.in.ManageCuentas;
import dev.ledgerflow.core.cuenta.domain.CuentaOption;
import dev.ledgerflow.core.cuenta.domain.TipoCuenta;
import dev.ledgerflow.core.shared.domain.ValidationException;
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
@RequestMapping(value = "/api/v1/empresas/{empresaId}/cuentas", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Cuentas", description = "Chart of accounts")
public class CuentaController {

    private final ManageCuentas cuentas;

    public CuentaController(ManageCuentas cuentas) {
        this.cuentas = cuentas;
    }

    @GetMapping
    @Operation(operationId = "listCuentas", summary = "Whole chart of accounts as a flat list ordered by numero")
    public List<CuentaView> list(@PathVariable long empresaId) {
        return cuentas.list(empresaId).stream().map(CuentaView::of).toList();
    }

    @GetMapping("/options")
    @Operation(operationId = "listCuentaOptions", summary = "Accounts for a selector, ordered by numero")
    public List<CuentaOption> options(
            @PathVariable long empresaId,
            @Parameter(description = "Only accounts of this type",
                    schema = @Schema(type = "string", allowableValues = {"acumulativa", "detalle"}))
            @RequestParam(required = false) String tipo,
            @Parameter(description = "Account to leave out") @RequestParam(required = false) Long exclude) {
        TipoCuenta filter = tipo == null ? null : TipoCuenta.from(tipo)
                .orElseThrow(() -> ValidationException.of("tipo", "El tipo debe ser acumulativa o detalle."));
        return cuentas.options(empresaId, filter, exclude);
    }

    @GetMapping("/{cuentaId}")
    @Operation(operationId = "getCuenta", summary = "Get an account")
    public CuentaView get(@PathVariable long empresaId, @PathVariable long cuentaId) {
        return CuentaView.of(cuentas.get(empresaId, cuentaId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createCuenta", summary = "Create an account")
    public CuentaView create(
            @PathVariable long empresaId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(schema = @Schema(implementation = CuentaRequest.class)))
            @RequestBody(required = false) Map<String, Object> body) {
        return CuentaView.of(cuentas.create(empresaId, CuentaRequest.read(body)));
    }

    @PutMapping("/{cuentaId}")
    @Operation(operationId = "updateCuenta", summary = "Update an account; changing its parent recalculates balances",
            description = "409 when changing the type of an account with movements, or turning one with sub-accounts into detalle.")
    public CuentaView update(
            @PathVariable long empresaId,
            @PathVariable long cuentaId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(schema = @Schema(implementation = CuentaRequest.class)))
            @RequestBody(required = false) Map<String, Object> body) {
        return CuentaView.of(cuentas.update(empresaId, cuentaId, CuentaRequest.read(body)));
    }

    @DeleteMapping("/{cuentaId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "deleteCuenta", summary = "Delete an account and its sub-accounts",
            description = "409 when the account or any of its sub-accounts has movements.")
    public void delete(@PathVariable long empresaId, @PathVariable long cuentaId) {
        cuentas.delete(empresaId, cuentaId);
    }
}
