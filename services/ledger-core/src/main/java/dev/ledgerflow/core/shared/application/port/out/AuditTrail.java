package dev.ledgerflow.core.shared.application.port.out;

/** Record of the writes made to the books. */
public interface AuditTrail {

    /** Registers a write of the current transaction; nothing is recorded if it rolls back. */
    void record(String action, long empresaId, long entityId);
}
