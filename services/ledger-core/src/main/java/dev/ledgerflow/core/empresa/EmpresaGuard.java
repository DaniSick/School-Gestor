package dev.ledgerflow.core.empresa;

import dev.ledgerflow.core.support.NotFoundException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Entry check of everything nested under an empresa. */
@Component
public class EmpresaGuard {

    private final EmpresaRepository repository;

    public EmpresaGuard(EmpresaRepository repository) {
        this.repository = repository;
    }

    /** For reads. */
    public void requireExists(long empresaId) {
        if (!repository.exists(empresaId)) {
            throw notFound();
        }
    }

    /**
     * For writes: locks the empresa row until the transaction ends, so accounting writes of one empresa run one after
     * another. The checks they make first (no cycles, account without movements, type not in use...) and the balances
     * they compute therefore stay true until they commit. Must be the first statement of the transaction.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void lock(long empresaId) {
        if (!repository.lock(empresaId)) {
            throw notFound();
        }
    }

    static NotFoundException notFound() {
        return new NotFoundException("Empresa no encontrada.");
    }
}
