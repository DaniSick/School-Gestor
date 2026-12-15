package dev.ledgerflow.core.balance.adapter.in.web;

import dev.ledgerflow.core.balance.application.port.in.AccountBalances;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Balances", description = "Denormalized account balances")
public class BalanceController {

    private final AccountBalances balances;

    public BalanceController(AccountBalances balances) {
        this.balances = balances;
    }

    @PostMapping("/api/v1/empresas/{empresaId}/balances/recalculate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "recalculateBalances", summary = "Rebuild every balance from the finalized journal entries")
    public void recalculate(@PathVariable long empresaId) {
        balances.rebuild(empresaId);
    }
}
