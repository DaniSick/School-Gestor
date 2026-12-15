package dev.ledgerflow.core.report;

public class EmpresaNotFoundException extends RuntimeException {

    public EmpresaNotFoundException(long empresaId) {
        super("Empresa " + empresaId + " no encontrada");
    }
}
