package dev.ledgerflow.core.empresa.application.port.out;

/** Something a new empresa starts with. Implemented by the features that own it, so empresa does not depend on them. */
public interface NewEmpresaSeeder {

    void seed(long empresaId);
}
