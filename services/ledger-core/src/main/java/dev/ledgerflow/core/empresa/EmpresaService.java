package dev.ledgerflow.core.empresa;

import dev.ledgerflow.core.cuenta.DefaultChart;
import dev.ledgerflow.core.support.FormInput;
import dev.ledgerflow.core.support.PageRequest;
import dev.ledgerflow.core.support.PageResponse;
import dev.ledgerflow.core.tipopoliza.DefaultTiposPoliza;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class EmpresaService {

    private final EmpresaRepository repository;
    private final EmpresaGuard guard;
    private final DefaultChart defaultChart;
    private final DefaultTiposPoliza defaultTipos;

    public EmpresaService(EmpresaRepository repository, EmpresaGuard guard, DefaultChart defaultChart,
                          DefaultTiposPoliza defaultTipos) {
        this.repository = repository;
        this.guard = guard;
        this.defaultChart = defaultChart;
        this.defaultTipos = defaultTipos;
    }

    @Transactional(readOnly = true)
    public PageResponse<EmpresaView> page(PageRequest page) {
        return PageResponse.of(repository.page(page), page, repository.count());
    }

    @Transactional(readOnly = true)
    public List<EmpresaOption> options() {
        return repository.options();
    }

    @Transactional(readOnly = true)
    public EmpresaView get(long id) {
        return repository.find(id).orElseThrow(EmpresaGuard::notFound);
    }

    /** Creates the empresa with its default journal types and chart of accounts. */
    public EmpresaView create(Map<String, Object> body) {
        EmpresaData data = validate(body, null, true);
        long id = repository.insert(data);
        defaultTipos.seed(id);
        defaultChart.seed(id);
        return get(id);
    }

    public EmpresaView update(long id, Map<String, Object> body) {
        guard.lock(id);
        repository.update(id, validate(body, id, get(id).estatus()));
        return get(id);
    }

    /** Deletes the empresa and, by cascade, all its accounts, journal types and entries. */
    public void delete(long id) {
        guard.lock(id);
        repository.delete(id);
    }

    private EmpresaData validate(Map<String, Object> body, Long id, boolean defaultEstatus) {
        FormInput input = FormInput.of(body);
        EmpresaData data = EmpresaData.from(input, defaultEstatus);
        rejectTaken(input, "nombre", data.nombre(), id);
        rejectTaken(input, "rfc", data.rfc(), id);
        input.errors().throwIfAny();
        return data;
    }

    private void rejectTaken(FormInput input, String column, String value, Long exceptId) {
        if (value != null && repository.valueTaken(column, value, exceptId)) {
            input.reject(column, "El valor del campo %s ya está en uso.");
        }
    }
}
