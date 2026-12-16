package dev.ledgerflow.core.empresa.application;

import dev.ledgerflow.core.empresa.application.port.in.EmpresaAccess;
import dev.ledgerflow.core.empresa.application.port.in.ManageEmpresas;
import dev.ledgerflow.core.empresa.application.port.out.EmpresaRepository;
import dev.ledgerflow.core.empresa.application.port.out.NewEmpresaSeeder;
import dev.ledgerflow.core.empresa.domain.Empresa;
import dev.ledgerflow.core.empresa.domain.EmpresaData;
import dev.ledgerflow.core.empresa.domain.EmpresaOption;
import dev.ledgerflow.core.shared.application.port.out.AuditTrail;
import dev.ledgerflow.core.shared.domain.EmpresaScope;
import dev.ledgerflow.core.shared.domain.NotFoundException;
import dev.ledgerflow.core.shared.domain.Page;
import dev.ledgerflow.core.shared.domain.PageRequest;
import dev.ledgerflow.core.shared.domain.Submission;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class EmpresaService implements ManageEmpresas, EmpresaAccess {

    private final EmpresaRepository repository;
    private final List<NewEmpresaSeeder> seeders;
    private final AuditTrail audit;

    public EmpresaService(EmpresaRepository repository, List<NewEmpresaSeeder> seeders, AuditTrail audit) {
        this.repository = repository;
        this.seeders = seeders;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Empresa> page(EmpresaScope scope, PageRequest page) {
        return repository.page(scope, page);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmpresaOption> options(EmpresaScope scope) {
        return repository.options(scope);
    }

    @Override
    @Transactional(readOnly = true)
    public Empresa get(long id) {
        return repository.find(id).orElseThrow(EmpresaService::notFound);
    }

    @Override
    public Empresa create(Submission<EmpresaData> submission) {
        long id = repository.insert(validate(submission, null).withDefaultEstatus(true));
        seeders.forEach(seeder -> seeder.seed(id));
        audit.record("empresa.create", id, id);
        return get(id);
    }

    @Override
    public Empresa update(long id, Submission<EmpresaData> submission) {
        lock(id);
        boolean estatus = get(id).data().estatus();
        repository.update(id, validate(submission, id).withDefaultEstatus(estatus));
        audit.record("empresa.update", id, id);
        return get(id);
    }

    @Override
    public void delete(long id) {
        lock(id);
        repository.delete(id);
        audit.record("empresa.delete", id, id);
    }

    @Override
    @Transactional(readOnly = true)
    public void requireExists(long empresaId) {
        if (!repository.exists(empresaId)) {
            throw notFound();
        }
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void lock(long empresaId) {
        if (!repository.lock(empresaId)) {
            throw notFound();
        }
    }

    /** @param id empresa being updated, null on create */
    private EmpresaData validate(Submission<EmpresaData> submission, Long id) {
        EmpresaData data = submission.data();
        if (data.nombre() != null && repository.nombreTaken(data.nombre(), id)) {
            submission.errors().add("nombre", "El valor del campo nombre ya está en uso.");
        }
        if (data.rfc() != null && repository.rfcTaken(data.rfc(), id)) {
            submission.errors().add("rfc", "El valor del campo RFC ya está en uso.");
        }
        return submission.orThrow();
    }

    private static NotFoundException notFound() {
        return new NotFoundException("Empresa no encontrada.");
    }
}
