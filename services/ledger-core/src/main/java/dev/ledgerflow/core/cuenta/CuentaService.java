package dev.ledgerflow.core.cuenta;

import static dev.ledgerflow.core.cuenta.CuentaRepository.ACUMULATIVA;
import static dev.ledgerflow.core.cuenta.CuentaRepository.DETALLE;

import dev.ledgerflow.core.balance.AccountHierarchy;
import dev.ledgerflow.core.balance.BalanceRepository;
import dev.ledgerflow.core.balance.BalanceService;
import dev.ledgerflow.core.empresa.EmpresaGuard;
import dev.ledgerflow.core.support.ConflictException;
import dev.ledgerflow.core.support.FormInput;
import dev.ledgerflow.core.support.NotFoundException;
import dev.ledgerflow.core.support.ValidationException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CuentaService {

    private final CuentaRepository repository;
    private final BalanceRepository balanceRepository;
    private final BalanceService balances;
    private final EmpresaGuard guard;

    public CuentaService(CuentaRepository repository, BalanceRepository balanceRepository, BalanceService balances,
                         EmpresaGuard guard) {
        this.repository = repository;
        this.balanceRepository = balanceRepository;
        this.balances = balances;
        this.guard = guard;
    }

    @Transactional(readOnly = true)
    public List<CuentaView> list(long empresaId) {
        guard.requireExists(empresaId);
        return repository.list(empresaId);
    }

    @Transactional(readOnly = true)
    public List<CuentaOption> options(long empresaId, String tipo, Long excludeId) {
        if (tipo != null && !isTipo(tipo)) {
            throw ValidationException.of("tipo", "El tipo debe ser acumulativa o detalle.");
        }
        guard.requireExists(empresaId);
        return repository.options(empresaId, tipo, excludeId);
    }

    @Transactional(readOnly = true)
    public CuentaView get(long empresaId, long id) {
        return repository.find(empresaId, id).orElseThrow(() -> new NotFoundException("Cuenta no encontrada."));
    }

    public CuentaView create(long empresaId, Map<String, Object> body) {
        guard.lock(empresaId);
        return get(empresaId, repository.insert(empresaId, validate(empresaId, body, null, null)));
    }

    public CuentaView update(long empresaId, long id, Map<String, Object> body) {
        guard.lock(empresaId);
        CuentaView current = get(empresaId, id);
        AccountHierarchy hierarchy = balanceRepository.hierarchy(empresaId);
        CuentaData data = validate(empresaId, body, current, hierarchy);

        if (!data.tipo().equals(current.tipo()) && repository.anyWithMovements(List.of(id))) {
            throw new ConflictException("No se puede cambiar el tipo de una cuenta con movimientos.");
        }
        if (data.tipo().equals(DETALLE) && hierarchy.hasChildren(id)) {
            throw new ConflictException("Una cuenta con subcuentas debe ser acumulativa.");
        }

        repository.update(empresaId, id, data);
        if (!Objects.equals(data.parentId(), current.parentId())) {
            // Re-parenting moves the branch's rolled-up amounts between ancestors.
            balances.recalculate(empresaId);
        }
        return get(empresaId, id);
    }

    /**
     * Deletes the account and its sub-accounts. Refused when any of them has movements: the cascade would remove
     * journal lines and corrupt posted entries.
     */
    public void delete(long empresaId, long id) {
        guard.lock(empresaId);
        get(empresaId, id);
        if (repository.anyWithMovements(balanceRepository.hierarchy(empresaId).branch(id))) {
            throw new ConflictException("No se puede eliminar: la cuenta o sus subcuentas tienen movimientos.");
        }
        repository.delete(empresaId, id);
    }

    /** @param current account being updated, null on create */
    private CuentaData validate(long empresaId, Map<String, Object> body, CuentaView current, AccountHierarchy hierarchy) {
        FormInput input = FormInput.of(body);
        Long id = current == null ? null : current.id();

        String numero = input.requiredString("numero", 30);
        if (numero != null && repository.numeroTaken(empresaId, numero, id)) {
            input.reject("numero", "El valor del campo %s ya está en uso.");
        }
        String nombre = input.requiredString("nombre", 255);
        String tipo = input.requiredString("tipo", 255);
        if (tipo != null && !isTipo(tipo)) {
            input.reject("tipo", "El campo %s seleccionado no es válido.");
        }

        Long parentId = input.optionalId("parent_id");
        if (parentId != null) {
            boolean summary = repository.find(empresaId, parentId).filter(p -> p.tipo().equals(ACUMULATIVA)).isPresent();
            if (!summary) {
                input.reject("parent_id", "La cuenta padre debe ser acumulativa y pertenecer a la empresa.");
            } else if (current != null && hierarchy.wouldCreateCycle(id, parentId)) {
                input.reject("parent_id", "Una cuenta no puede depender de sí misma ni de sus subcuentas.");
            }
        } else if (current != null && !input.has("parent_id")) {
            parentId = current.parentId();
        }
        input.errors().throwIfAny();
        return new CuentaData(parentId, numero, nombre, tipo);
    }

    private static boolean isTipo(String tipo) {
        return tipo.equals(ACUMULATIVA) || tipo.equals(DETALLE);
    }
}
