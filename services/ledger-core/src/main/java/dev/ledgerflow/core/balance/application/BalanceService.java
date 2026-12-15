package dev.ledgerflow.core.balance.application;

import dev.ledgerflow.core.balance.application.port.in.AccountBalances;
import dev.ledgerflow.core.balance.application.port.out.BalanceRepository;
import dev.ledgerflow.core.balance.domain.BalanceRollup;
import dev.ledgerflow.core.empresa.application.port.in.EmpresaAccess;
import dev.ledgerflow.core.shared.application.port.out.AuditTrail;
import dev.ledgerflow.core.shared.domain.Movement;
import java.util.Collection;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BalanceService implements AccountBalances {

    private final BalanceRepository repository;
    private final EmpresaAccess empresas;
    private final AuditTrail audit;

    public BalanceService(BalanceRepository repository, EmpresaAccess empresas, AuditTrail audit) {
        this.repository = repository;
        this.empresas = empresas;
        this.audit = audit;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void apply(long empresaId, Collection<Movement> movements) {
        BalanceRollup rollup = new BalanceRollup(repository.hierarchy(empresaId));
        movements.forEach(rollup::add);
        repository.increment(rollup.changes());
    }

    @Override
    public void rebuild(long empresaId) {
        // Overwrites what concurrent postings would add, so it needs the lock even when it is a transaction by itself.
        empresas.lock(empresaId);
        BalanceRollup rollup = new BalanceRollup(repository.hierarchy(empresaId));
        repository.totals(empresaId).forEach(rollup::add);
        repository.replace(rollup.totals());
        audit.record("balances.recalculate", empresaId, empresaId);
    }
}
