package dev.ledgerflow.core.tipopoliza;

import dev.ledgerflow.core.empresa.EmpresaGuard;
import dev.ledgerflow.core.support.ConflictException;
import dev.ledgerflow.core.support.FormInput;
import dev.ledgerflow.core.support.NotFoundException;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TipoPolizaService {

    private record Data(String tipo, String descripcion) {
    }

    private final TipoPolizaRepository repository;
    private final EmpresaGuard guard;

    public TipoPolizaService(TipoPolizaRepository repository, EmpresaGuard guard) {
        this.repository = repository;
        this.guard = guard;
    }

    @Transactional(readOnly = true)
    public List<TipoPolizaView> list(long empresaId) {
        guard.requireExists(empresaId);
        return repository.list(empresaId);
    }

    @Transactional(readOnly = true)
    public TipoPolizaView get(long empresaId, long id) {
        return repository.find(empresaId, id)
                .orElseThrow(() -> new NotFoundException("Tipo de póliza no encontrado."));
    }

    public TipoPolizaView create(long empresaId, Map<String, Object> body) {
        guard.lock(empresaId);
        Data data = validate(empresaId, body, null);
        return get(empresaId, repository.insert(empresaId, data.tipo(), data.descripcion()));
    }

    public TipoPolizaView update(long empresaId, long id, Map<String, Object> body) {
        guard.lock(empresaId);
        Data data = validate(empresaId, body, get(empresaId, id));
        repository.update(empresaId, id, data.tipo(), data.descripcion());
        return get(empresaId, id);
    }

    /** Refused while in use: the foreign key would cascade to the journal entries. */
    public void delete(long empresaId, long id) {
        guard.lock(empresaId);
        get(empresaId, id);
        if (repository.inUse(id)) {
            throw new ConflictException("No se puede eliminar: hay pólizas de este tipo.");
        }
        repository.delete(empresaId, id);
    }

    /** @param current journal type being updated, null on create */
    private Data validate(long empresaId, Map<String, Object> body, TipoPolizaView current) {
        FormInput input = FormInput.of(body);
        String tipo = input.requiredString("tipo", 20);
        if (tipo != null && repository.tipoTaken(empresaId, tipo, current == null ? null : current.id())) {
            input.reject("tipo", "El valor del campo %s ya está en uso.");
        }
        String descripcion = current != null && !input.has("descripcion")
                ? current.descripcion()
                : input.optionalString("descripcion", 255);
        input.errors().throwIfAny();
        return new Data(tipo, descripcion);
    }
}
