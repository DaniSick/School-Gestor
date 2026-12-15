package dev.ledgerflow.core.cuenta.application;

import dev.ledgerflow.core.cuenta.application.port.out.CuentaRepository;
import dev.ledgerflow.core.cuenta.domain.CuentaData;
import dev.ledgerflow.core.cuenta.domain.TipoCuenta;
import dev.ledgerflow.core.empresa.application.port.out.NewEmpresaSeeder;
import java.util.List;
import org.springframework.stereotype.Service;

/** Chart of accounts every new empresa starts with. */
@Service
public class DefaultChart implements NewEmpresaSeeder {

    private record Group(String numero, String nombre, List<Detail> details) {
    }

    private record Detail(String numero, String nombre) {
    }

    private static final List<Group> GROUPS = List.of(
            new Group("1100", "Efectivo y Equivalentes", List.of(
                    new Detail("1101", "Caja"),
                    new Detail("1102", "Bancos"))),
            new Group("1200", "Cuentas por Cobrar", List.of(
                    new Detail("1201", "Clientes"),
                    new Detail("1202", "Documentos por Cobrar"))),
            new Group("1300", "Inventarios", List.of(
                    new Detail("1301", "Materias Primas"),
                    new Detail("1302", "Productos Terminados"))));

    private final CuentaRepository repository;

    public DefaultChart(CuentaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void seed(long empresaId) {
        for (Group group : GROUPS) {
            long parentId = repository.insert(empresaId,
                    new CuentaData(null, group.numero(), group.nombre(), TipoCuenta.ACUMULATIVA));
            for (Detail detail : group.details()) {
                repository.insert(empresaId,
                        new CuentaData(parentId, detail.numero(), detail.nombre(), TipoCuenta.DETALLE));
            }
        }
    }
}
