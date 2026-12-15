package dev.ledgerflow.core.tipopoliza.application;

import dev.ledgerflow.core.empresa.application.port.out.NewEmpresaSeeder;
import dev.ledgerflow.core.tipopoliza.application.port.out.TipoPolizaRepository;
import org.springframework.stereotype.Service;

/** Journal types every new empresa starts with. */
@Service
public class DefaultTiposPoliza implements NewEmpresaSeeder {

    private final TipoPolizaRepository repository;

    public DefaultTiposPoliza(TipoPolizaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void seed(long empresaId) {
        repository.insert(empresaId, "Eg", "Egreso");
        repository.insert(empresaId, "Ig", "Ingreso");
        repository.insert(empresaId, "Dr", "Diario");
    }
}
