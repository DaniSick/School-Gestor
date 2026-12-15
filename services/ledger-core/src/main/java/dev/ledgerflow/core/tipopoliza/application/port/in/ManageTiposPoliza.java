package dev.ledgerflow.core.tipopoliza.application.port.in;

import dev.ledgerflow.core.shared.domain.Submission;
import dev.ledgerflow.core.tipopoliza.domain.TipoPoliza;
import java.util.List;

public interface ManageTiposPoliza {

    List<TipoPoliza> list(long empresaId);

    TipoPoliza get(long empresaId, long id);

    TipoPoliza create(long empresaId, Submission<TipoPolizaCommand> submission);

    TipoPoliza update(long empresaId, long id, Submission<TipoPolizaCommand> submission);

    /** Refused while any journal entry uses it. */
    void delete(long empresaId, long id);
}
