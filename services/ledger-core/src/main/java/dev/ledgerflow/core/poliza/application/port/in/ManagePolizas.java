package dev.ledgerflow.core.poliza.application.port.in;

import dev.ledgerflow.core.poliza.domain.Poliza;
import dev.ledgerflow.core.poliza.domain.PolizaData;
import dev.ledgerflow.core.poliza.domain.PolizaHeader;
import dev.ledgerflow.core.shared.domain.Page;
import dev.ledgerflow.core.shared.domain.PageRequest;
import dev.ledgerflow.core.shared.domain.Submission;

/** Journal entries. There is no delete on purpose: posted entries are corrected by editing (audit trail). */
public interface ManagePolizas {

    /** Newest fecha first, then newest id. */
    Page<PolizaHeader> page(long empresaId, PageRequest page);

    Poliza get(long empresaId, long id);

    /** Posts an entry and adds its lines to the balances. */
    Poliza create(long empresaId, Submission<PolizaData> submission);

    /** Replaces an entry; balances receive the difference between its previous lines and the new ones. */
    Poliza update(long empresaId, long id, Submission<PolizaData> submission);
}
