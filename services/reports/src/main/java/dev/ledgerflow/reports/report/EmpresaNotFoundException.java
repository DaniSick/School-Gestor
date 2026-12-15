package dev.ledgerflow.reports.report;

public class EmpresaNotFoundException extends RuntimeException {

    public EmpresaNotFoundException(long empresaId) {
        super("Empresa " + empresaId + " no encontrada");
    }
}
