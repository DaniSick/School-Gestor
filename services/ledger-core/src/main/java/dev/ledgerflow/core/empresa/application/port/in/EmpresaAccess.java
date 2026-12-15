package dev.ledgerflow.core.empresa.application.port.in;

/** Entry check of every use case about something an empresa owns. Both methods fail when it does not exist. */
public interface EmpresaAccess {

    /** For reads. */
    void requireExists(long empresaId);

    /**
     * For writes: locks the empresa until the transaction ends, so accounting writes of one empresa run one after
     * another. The checks they make first (no cycles, account without movements, type not in use...) and the balances
     * they compute therefore stay true until they commit. Must come first in the transaction.
     */
    void lock(long empresaId);
}
