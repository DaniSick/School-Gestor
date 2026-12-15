package dev.ledgerflow.core.cuenta.application.port.in;

import java.util.Collection;
import java.util.Set;

/** What posting a journal entry needs to know about accounts. */
public interface DetailAccountLookup {

    /** Which of the given accounts are detail accounts of the empresa, i.e. may receive movements. */
    Set<Long> detailAccounts(long empresaId, Collection<Long> ids);
}
