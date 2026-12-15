package dev.ledgerflow.core.tipopoliza.application.port.in;

/** What posting a journal entry needs to know about journal types. */
public interface TipoPolizaLookup {

    boolean belongsTo(long empresaId, long tipoPolizaId);
}
