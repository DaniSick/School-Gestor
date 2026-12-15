package dev.ledgerflow.core.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** One log line per committed write; the acting user comes from the log pattern ({@link ActingUserFilter}). */
@Component
public class AuditLog {

    private static final Logger log = LoggerFactory.getLogger("ledger.audit");

    public void record(String action, long empresaId, long entityId) {
        log.info("action={} empresa={} id={}", action, empresaId, entityId);
    }
}
