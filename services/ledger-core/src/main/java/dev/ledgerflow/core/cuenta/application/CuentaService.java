package dev.ledgerflow.core.cuenta.application;

import dev.ledgerflow.core.balance.application.port.in.AccountBalances;
import dev.ledgerflow.core.cuenta.application.port.in.CuentaCommand;
import dev.ledgerflow.core.cuenta.application.port.in.DetailAccountLookup;
import dev.ledgerflow.core.cuenta.application.port.in.ManageCuentas;
import dev.ledgerflow.core.cuenta.application.port.out.CuentaRepository;
import dev.ledgerflow.core.cuenta.domain.Cuenta;
import dev.ledgerflow.core.cuenta.domain.CuentaData;
import dev.ledgerflow.core.cuenta.domain.CuentaOption;
import dev.ledgerflow.core.cuenta.domain.TipoCuenta;
import dev.ledgerflow.core.empresa.application.port.in.EmpresaAccess;
import dev.ledgerflow.core.shared.application.port.out.AuditTrail;
import dev.ledgerflow.core.shared.domain.AccountHierarchy;
import dev.ledgerflow.core.shared.domain.ConflictException;
import dev.ledgerflow.core.shared.domain.NotFoundException;
import dev.ledgerflow.core.shared.domain.Submission;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CuentaService implements ManageCuentas, DetailAccountLookup {

    private final CuentaRepository repository;
    private final AccountBalances balances;
    private final EmpresaAccess empresas;
    private final AuditTrail audit;

    public CuentaService(CuentaRepository repository, AccountBalances balances, EmpresaAccess empresas, AuditTrail audit) {
        this.repository = repository;
        this.balances = balances;
        this.empresas = empresas;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Cuenta> list(long empresaId) {
        empresas.requireExists(empresaId);
        return repository.list(empresaId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CuentaOption> options(long empresaId, TipoCuenta tipo, Long excludeId) {
        empresas.requireExists(empresaId);
        return repository.options(empresaId, tipo, excludeId);
    }

    @Override
    @Transactional(readOnly = true)
    public Cuenta get(long empresaId, long id) {
        return repository.find(empresaId, id).orElseThrow(() -> new NotFoundException("Cuenta no encontrada."));
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Long> detailAccounts(long empresaId, Collection<Long> ids) {
        return repository.detailAccounts(empresaId, ids);
    }

    @Override
    public Cuenta create(long empresaId, Submission<CuentaCommand> submission) {
        empresas.lock(empresaId);
        rejectTakenNumero(empresaId, submission, null);
        rejectUnusableParent(empresaId, submission);
        long id = repository.insert(empresaId, submission.orThrow().data());
        audit.record("cuenta.create", empresaId, id);
        return get(empresaId, id);
    }

    @Override
    public Cuenta update(long empresaId, long id, Submission<CuentaCommand> submission) {
        empresas.lock(empresaId);
        CuentaData current = get(empresaId, id).data();
        AccountHierarchy hierarchy = hierarchy(empresaId);

        rejectTakenNumero(empresaId, submission, id);
        Long newParent = submission.data().data().parentId();
        if (rejectUnusableParent(empresaId, submission) && newParent != null && hierarchy.wouldCreateCycle(id, newParent)) {
            submission.errors().add("parent_id", "Una cuenta no puede depender de sí misma ni de sus subcuentas.");
        }
        CuentaCommand command = submission.orThrow();
        CuentaData data = command.data();
        if (command.keepParent()) {
            data = new CuentaData(current.parentId(), data.numero(), data.nombre(), data.tipo());
        }

        if (data.tipo() != current.tipo() && repository.anyWithMovements(List.of(id))) {
            throw new ConflictException("No se puede cambiar el tipo de una cuenta con movimientos.");
        }
        if (data.tipo() == TipoCuenta.DETALLE && hierarchy.hasChildren(id)) {
            throw new ConflictException("Una cuenta con subcuentas debe ser acumulativa.");
        }

        repository.update(empresaId, id, data);
        if (!Objects.equals(data.parentId(), current.parentId())) {
            balances.rebuild(empresaId);
        }
        audit.record("cuenta.update", empresaId, id);
        return get(empresaId, id);
    }

    @Override
    public void delete(long empresaId, long id) {
        empresas.lock(empresaId);
        get(empresaId, id);
        // Journal lines are deleted with their account, which would corrupt posted entries.
        if (repository.anyWithMovements(hierarchy(empresaId).branch(id))) {
            throw new ConflictException("No se puede eliminar: la cuenta o sus subcuentas tienen movimientos.");
        }
        repository.delete(empresaId, id);
        audit.record("cuenta.delete", empresaId, id);
    }

    private AccountHierarchy hierarchy(long empresaId) {
        Map<Long, Long> parents = new HashMap<>();
        repository.list(empresaId).forEach(cuenta -> parents.put(cuenta.id(), cuenta.data().parentId()));
        return new AccountHierarchy(parents);
    }

    private void rejectTakenNumero(long empresaId, Submission<CuentaCommand> submission, Long exceptId) {
        String numero = submission.data().data().numero();
        if (numero != null && repository.numeroTaken(empresaId, numero, exceptId)) {
            submission.errors().add("numero", "El valor del campo número ya está en uso.");
        }
    }

    /** Returns whether the parent, if any, is a summary account of the empresa. */
    private boolean rejectUnusableParent(long empresaId, Submission<CuentaCommand> submission) {
        Long parentId = submission.data().data().parentId();
        boolean usable = parentId == null || repository.find(empresaId, parentId)
                .filter(parent -> parent.data().tipo() == TipoCuenta.ACUMULATIVA).isPresent();
        if (!usable) {
            submission.errors().add("parent_id", "La cuenta padre debe ser acumulativa y pertenecer a la empresa.");
        }
        return usable;
    }
}
