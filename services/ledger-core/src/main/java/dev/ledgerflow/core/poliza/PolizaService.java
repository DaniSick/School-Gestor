package dev.ledgerflow.core.poliza;

import dev.ledgerflow.core.balance.BalanceService;
import dev.ledgerflow.core.balance.Movement;
import dev.ledgerflow.core.cuenta.CuentaRepository;
import dev.ledgerflow.core.empresa.EmpresaGuard;
import dev.ledgerflow.core.support.NotFoundException;
import dev.ledgerflow.core.support.PageRequest;
import dev.ledgerflow.core.support.PageResponse;
import dev.ledgerflow.core.tipopoliza.TipoPolizaRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Posts and edits journal entries (pólizas). Posted entries are corrected by editing, never deleted (audit trail).
 * The entry, its lines and every balance update are committed together or not at all.
 */
@Service
@Transactional
public class PolizaService {

    private final PolizaRepository repository;
    private final TipoPolizaRepository tipos;
    private final CuentaRepository cuentas;
    private final BalanceService balances;
    private final EmpresaGuard guard;

    public PolizaService(PolizaRepository repository, TipoPolizaRepository tipos, CuentaRepository cuentas,
                         BalanceService balances, EmpresaGuard guard) {
        this.repository = repository;
        this.tipos = tipos;
        this.cuentas = cuentas;
        this.balances = balances;
        this.guard = guard;
    }

    @Transactional(readOnly = true)
    public PageResponse<PolizaSummary> page(long empresaId, PageRequest page) {
        guard.requireExists(empresaId);
        return PageResponse.of(repository.page(empresaId, page), page, repository.count(empresaId));
    }

    @Transactional(readOnly = true)
    public PolizaDetail get(long empresaId, long id) {
        PolizaSummary poliza = repository.find(empresaId, id).orElseThrow(PolizaService::notFound);
        return PolizaDetail.of(poliza, repository.lineas(id));
    }

    public PolizaDetail create(long empresaId, Map<String, Object> body) {
        guard.lock(empresaId);
        PolizaData data = validate(empresaId, body);
        long id = repository.insert(empresaId, data);
        balances.apply(empresaId, data.lineas().stream().map(LineaData::movement).toList());
        return get(empresaId, id);
    }

    /** Replaces header and lines; balances receive the difference between the previous lines and the new ones. */
    public PolizaDetail update(long empresaId, long id, Map<String, Object> body) {
        guard.lock(empresaId);
        if (!repository.lock(empresaId, id)) {
            throw notFound();
        }
        PolizaData data = validate(empresaId, body);

        List<Movement> movements = new ArrayList<>();
        repository.movements(id).forEach(previous -> movements.add(previous.reversed()));
        data.lineas().forEach(linea -> movements.add(linea.movement()));

        repository.replace(empresaId, id, data);
        balances.apply(empresaId, movements);
        return get(empresaId, id);
    }

    private PolizaData validate(long empresaId, Map<String, Object> body) {
        return PolizaData.from(body,
                tipoId -> tipos.find(empresaId, tipoId).isPresent(),
                cuentaIds -> cuentas.detailAccounts(empresaId, cuentaIds));
    }

    private static NotFoundException notFound() {
        return new NotFoundException("Póliza no encontrada.");
    }
}
