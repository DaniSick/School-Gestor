package dev.ledgerflow.core.poliza.application.port.out;

import dev.ledgerflow.core.poliza.domain.Poliza;
import dev.ledgerflow.core.poliza.domain.PolizaData;
import dev.ledgerflow.core.poliza.domain.PolizaHeader;
import dev.ledgerflow.core.shared.domain.Movement;
import dev.ledgerflow.core.shared.domain.Page;
import dev.ledgerflow.core.shared.domain.PageRequest;
import java.util.List;
import java.util.Optional;

public interface PolizaRepository {

    /** Newest fecha first, then newest id. */
    Page<PolizaHeader> page(long empresaId, PageRequest page);

    Optional<Poliza> find(long empresaId, long id);

    /** Locks the entry until the end of the transaction; false when the empresa has no such entry. */
    boolean lock(long empresaId, long id);

    /** Amounts currently posted by the entry. */
    List<Movement> movements(long polizaId);

    /** Inserts a finalized entry with its lines and returns its id. */
    long insert(long empresaId, PolizaData data);

    /** Replaces header and lines. */
    void replace(long empresaId, long id, PolizaData data);
}
