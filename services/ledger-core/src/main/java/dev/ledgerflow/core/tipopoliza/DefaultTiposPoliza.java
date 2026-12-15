package dev.ledgerflow.core.tipopoliza;

import org.springframework.stereotype.Component;

/** Journal types every new empresa starts with. */
@Component
public class DefaultTiposPoliza {

    private final TipoPolizaRepository repository;

    public DefaultTiposPoliza(TipoPolizaRepository repository) {
        this.repository = repository;
    }

    public void seed(long empresaId) {
        repository.insert(empresaId, "Eg", "Egreso");
        repository.insert(empresaId, "Ig", "Ingreso");
        repository.insert(empresaId, "Dr", "Diario");
    }
}
