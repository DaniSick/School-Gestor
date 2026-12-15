package dev.ledgerflow.core.cuenta;

import java.util.List;
import org.springframework.stereotype.Component;

/** Chart of accounts every new empresa starts with. */
@Component
public class DefaultChart {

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

    public void seed(long empresaId) {
        for (Group group : GROUPS) {
            long parentId = repository.insert(empresaId,
                    new CuentaData(null, group.numero(), group.nombre(), CuentaRepository.ACUMULATIVA));
            for (Detail detail : group.details()) {
                repository.insert(empresaId,
                        new CuentaData(parentId, detail.numero(), detail.nombre(), CuentaRepository.DETALLE));
            }
        }
    }
}
