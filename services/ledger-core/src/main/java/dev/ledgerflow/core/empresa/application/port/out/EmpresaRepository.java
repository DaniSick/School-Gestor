package dev.ledgerflow.core.empresa.application.port.out;

import dev.ledgerflow.core.empresa.domain.Empresa;
import dev.ledgerflow.core.empresa.domain.EmpresaData;
import dev.ledgerflow.core.empresa.domain.EmpresaOption;
import dev.ledgerflow.core.empresa.domain.Rfc;
import dev.ledgerflow.core.shared.domain.EmpresaScope;
import dev.ledgerflow.core.shared.domain.Page;
import dev.ledgerflow.core.shared.domain.PageRequest;
import java.util.List;
import java.util.Optional;

public interface EmpresaRepository {

    /** Ordered by nombre. */
    Page<Empresa> page(EmpresaScope scope, PageRequest page);

    /** Ordered by nombre. */
    List<EmpresaOption> options(EmpresaScope scope);

    Optional<Empresa> find(long id);

    boolean exists(long id);

    /** Locks the empresa until the end of the transaction; false when it does not exist. */
    boolean lock(long id);

    /** @param exceptId empresa to ignore, or null */
    boolean nombreTaken(String nombre, Long exceptId);

    /** @param exceptId empresa to ignore, or null */
    boolean rfcTaken(Rfc rfc, Long exceptId);

    /** Returns the new id. */
    long insert(EmpresaData data);

    void update(long id, EmpresaData data);

    void delete(long id);
}
