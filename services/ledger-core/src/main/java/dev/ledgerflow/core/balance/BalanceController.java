package dev.ledgerflow.core.balance;

import dev.ledgerflow.core.empresa.EmpresaGuard;
import dev.ledgerflow.core.security.AuditLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Balances", description = "Denormalized account balances")
public class BalanceController {

    private final BalanceService service;
    private final EmpresaGuard guard;
    private final TransactionOperations transaction;
    private final AuditLog audit;

    public BalanceController(BalanceService service, EmpresaGuard guard, TransactionOperations transaction, AuditLog audit) {
        this.service = service;
        this.guard = guard;
        this.transaction = transaction;
        this.audit = audit;
    }

    @PostMapping("/api/v1/empresas/{empresaId}/balances/recalculate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "recalculateBalances", summary = "Rebuild every balance from the finalized journal entries")
    public void recalculate(@PathVariable long empresaId) {
        transaction.executeWithoutResult(status -> {
            guard.lock(empresaId);
            service.recalculate(empresaId);
        });
        audit.record("balances.recalculate", empresaId, empresaId);
    }
}
