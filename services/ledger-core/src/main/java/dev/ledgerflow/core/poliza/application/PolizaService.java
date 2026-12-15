package dev.ledgerflow.core.poliza.application;

import dev.ledgerflow.core.balance.application.port.in.AccountBalances;
import dev.ledgerflow.core.cuenta.application.port.in.DetailAccountLookup;
import dev.ledgerflow.core.empresa.application.port.in.EmpresaAccess;
import dev.ledgerflow.core.poliza.application.port.in.ManagePolizas;
import dev.ledgerflow.core.poliza.application.port.out.PolizaRepository;
import dev.ledgerflow.core.poliza.domain.DoubleEntry;
import dev.ledgerflow.core.poliza.domain.Poliza;
import dev.ledgerflow.core.poliza.domain.PolizaData;
import dev.ledgerflow.core.poliza.domain.PolizaHeader;
import dev.ledgerflow.core.shared.application.port.out.AuditTrail;
import dev.ledgerflow.core.shared.domain.Movement;
import dev.ledgerflow.core.shared.domain.NotFoundException;
import dev.ledgerflow.core.shared.domain.Page;
import dev.ledgerflow.core.shared.domain.PageRequest;
import dev.ledgerflow.core.shared.domain.Submission;
import dev.ledgerflow.core.tipopoliza.application.port.in.TipoPolizaLookup;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** An entry, its lines and every balance update are committed together or not at all. */
@Service
@Transactional
public class PolizaService implements ManagePolizas {

    private final PolizaRepository repository;
    private final TipoPolizaLookup tipos;
    private final DetailAccountLookup cuentas;
    private final AccountBalances balances;
    private final EmpresaAccess empresas;
    private final AuditTrail audit;

    public PolizaService(PolizaRepository repository, TipoPolizaLookup tipos, DetailAccountLookup cuentas,
                         AccountBalances balances, EmpresaAccess empresas, AuditTrail audit) {
        this.repository = repository;
        this.tipos = tipos;
        this.cuentas = cuentas;
        this.balances = balances;
        this.empresas = empresas;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PolizaHeader> page(long empresaId, PageRequest page) {
        empresas.requireExists(empresaId);
        return repository.page(empresaId, page);
    }

    @Override
    @Transactional(readOnly = true)
    public Poliza get(long empresaId, long id) {
        return repository.find(empresaId, id).orElseThrow(PolizaService::notFound);
    }

    @Override
    public Poliza create(long empresaId, Submission<PolizaData> submission) {
        empresas.lock(empresaId);
        PolizaData data = validate(empresaId, submission);
        long id = repository.insert(empresaId, data);
        balances.apply(empresaId, data.movements());
        audit.record("poliza.create", empresaId, id);
        return get(empresaId, id);
    }

    @Override
    public Poliza update(long empresaId, long id, Submission<PolizaData> submission) {
        empresas.lock(empresaId);
        if (!repository.lock(empresaId, id)) {
            throw notFound();
        }
        PolizaData data = validate(empresaId, submission);

        List<Movement> changes = new ArrayList<>(data.movements());
        repository.movements(id).forEach(previous -> changes.add(previous.reversed()));

        repository.replace(empresaId, id, data);
        balances.apply(empresaId, changes);
        audit.record("poliza.update", empresaId, id);
        return get(empresaId, id);
    }

    private PolizaData validate(long empresaId, Submission<PolizaData> submission) {
        PolizaData data = submission.data();
        if (data.tipoPolizaId() != null && !tipos.belongsTo(empresaId, data.tipoPolizaId())) {
            submission.errors().add("tipo_poliza_id", "El campo tipo de póliza seleccionado no es válido.");
        }

        Set<Long> usable = cuentas.detailAccounts(empresaId, data.lineas().stream()
                .map(PolizaData.Linea::cuentaId).filter(Objects::nonNull).collect(Collectors.toSet()));
        for (int i = 0; i < data.lineas().size(); i++) {
            Long cuentaId = data.lineas().get(i).cuentaId();
            if (cuentaId != null && !usable.contains(cuentaId)) {
                submission.errors().add("lineas." + i + ".cuenta_id", "La cuenta debe ser de detalle y pertenecer a la empresa.");
            }
        }
        submission.orThrow();

        DoubleEntry.check(data, submission.errors());
        return submission.orThrow();
    }

    private static NotFoundException notFound() {
        return new NotFoundException("Póliza no encontrada.");
    }
}
