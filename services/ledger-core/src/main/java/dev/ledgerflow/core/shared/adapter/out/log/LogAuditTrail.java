package dev.ledgerflow.core.shared.adapter.out.log;

import dev.ledgerflow.core.shared.application.port.out.AuditTrail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** One log line per committed write; the acting user comes from the log context. */
@Component
class LogAuditTrail implements AuditTrail {

    private static final Logger log = LoggerFactory.getLogger("ledger.audit");

    @Override
    public void record(String action, long empresaId, long entityId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                log.info("action={} empresa={} id={}", action, empresaId, entityId);
            }
        });
    }
}
