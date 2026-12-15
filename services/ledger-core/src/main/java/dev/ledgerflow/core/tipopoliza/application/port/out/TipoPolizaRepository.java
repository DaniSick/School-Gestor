package dev.ledgerflow.core.tipopoliza.application.port.out;

import dev.ledgerflow.core.tipopoliza.domain.TipoPoliza;
import java.util.List;
import java.util.Optional;

public interface TipoPolizaRepository {

    /** Ordered by tipo. */
    List<TipoPoliza> list(long empresaId);

    Optional<TipoPoliza> find(long empresaId, long id);

    /** @param exceptId journal type to ignore, or null */
    boolean tipoTaken(long empresaId, String tipo, Long exceptId);

    /** Whether any journal entry has this type. */
    boolean inUse(long id);

    /** Returns the new id. */
    long insert(long empresaId, String tipo, String descripcion);

    void update(long empresaId, TipoPoliza tipoPoliza);

    void delete(long empresaId, long id);
}
