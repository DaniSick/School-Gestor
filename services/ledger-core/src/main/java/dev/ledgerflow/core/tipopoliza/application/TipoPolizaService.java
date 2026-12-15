package dev.ledgerflow.core.tipopoliza.application;

import dev.ledgerflow.core.empresa.application.port.in.EmpresaAccess;
import dev.ledgerflow.core.shared.application.port.out.AuditTrail;
import dev.ledgerflow.core.shared.domain.ConflictException;
import dev.ledgerflow.core.shared.domain.NotFoundException;
import dev.ledgerflow.core.shared.domain.Submission;
import dev.ledgerflow.core.tipopoliza.application.port.in.ManageTiposPoliza;
import dev.ledgerflow.core.tipopoliza.application.port.in.TipoPolizaCommand;
import dev.ledgerflow.core.tipopoliza.application.port.in.TipoPolizaLookup;
import dev.ledgerflow.core.tipopoliza.application.port.out.TipoPolizaRepository;
import dev.ledgerflow.core.tipopoliza.domain.TipoPoliza;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TipoPolizaService implements ManageTiposPoliza, TipoPolizaLookup {

    private final TipoPolizaRepository repository;
    private final EmpresaAccess empresas;
    private final AuditTrail audit;

    public TipoPolizaService(TipoPolizaRepository repository, EmpresaAccess empresas, AuditTrail audit) {
        this.repository = repository;
        this.empresas = empresas;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TipoPoliza> list(long empresaId) {
        empresas.requireExists(empresaId);
        return repository.list(empresaId);
    }

    @Override
    @Transactional(readOnly = true)
    public TipoPoliza get(long empresaId, long id) {
        return repository.find(empresaId, id)
                .orElseThrow(() -> new NotFoundException("Tipo de póliza no encontrado."));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean belongsTo(long empresaId, long tipoPolizaId) {
        return repository.find(empresaId, tipoPolizaId).isPresent();
    }

    @Override
    public TipoPoliza create(long empresaId, Submission<TipoPolizaCommand> submission) {
        empresas.lock(empresaId);
        TipoPolizaCommand command = validate(empresaId, submission, null);
        long id = repository.insert(empresaId, command.tipo(), command.descripcion());
        audit.record("tipo_poliza.create", empresaId, id);
        return get(empresaId, id);
    }

    @Override
    public TipoPoliza update(long empresaId, long id, Submission<TipoPolizaCommand> submission) {
        empresas.lock(empresaId);
        TipoPoliza current = get(empresaId, id);
        TipoPolizaCommand command = validate(empresaId, submission, id);
        repository.update(empresaId, new TipoPoliza(id, command.tipo(),
                command.keepDescripcion() ? current.descripcion() : command.descripcion()));
        audit.record("tipo_poliza.update", empresaId, id);
        return get(empresaId, id);
    }

    @Override
    public void delete(long empresaId, long id) {
        empresas.lock(empresaId);
        get(empresaId, id);
        // Deleting it would cascade to the journal entries.
        if (repository.inUse(id)) {
            throw new ConflictException("No se puede eliminar: hay pólizas de este tipo.");
        }
        repository.delete(empresaId, id);
        audit.record("tipo_poliza.delete", empresaId, id);
    }

    /** @param id journal type being updated, null on create */
    private TipoPolizaCommand validate(long empresaId, Submission<TipoPolizaCommand> submission, Long id) {
        String tipo = submission.data().tipo();
        if (tipo != null && repository.tipoTaken(empresaId, tipo, id)) {
            submission.errors().add("tipo", "El valor del campo tipo ya está en uso.");
        }
        return submission.orThrow();
    }
}
