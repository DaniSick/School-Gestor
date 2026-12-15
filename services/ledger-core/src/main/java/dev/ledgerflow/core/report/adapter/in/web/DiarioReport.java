package dev.ledgerflow.core.report.adapter.in.web;

import dev.ledgerflow.core.report.domain.Diario;
import dev.ledgerflow.core.report.domain.ReportEmpresa;
import dev.ledgerflow.core.shared.domain.Money;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

public record DiarioReport(ReportEmpresa empresa, LocalDate desde, LocalDate hasta, List<Poliza> polizas, Totales totales) {

    @Schema(name = "DiarioPoliza")
    public record Poliza(long id, LocalDate fecha, String tipo,
                         @Schema(types = {"string", "null"}) String tipoDescripcion, String descripcion,
                         String totalCargos, String totalAbonos, List<Linea> lineas) {
    }

    @Schema(name = "DiarioLinea")
    public record Linea(String cuentaNumero, String cuentaNombre,
                        @Schema(types = {"string", "null"}) String descripcion, String cargo, String abono) {
    }

    @Schema(name = "DiarioTotales")
    public record Totales(String cargos, String abonos) {
    }

    static DiarioReport of(Diario d) {
        return new DiarioReport(d.empresa(), d.periodo().desde(), d.periodo().hasta(),
                d.polizas().stream().map(DiarioReport::poliza).toList(),
                new Totales(Money.format(d.totalCargos()), Money.format(d.totalAbonos())));
    }

    private static Poliza poliza(Diario.Poliza p) {
        return new Poliza(p.id(), p.fecha(), p.tipo(), p.tipoDescripcion(), p.descripcion(),
                Money.format(p.totalCargos()), Money.format(p.totalAbonos()),
                p.lineas().stream()
                        .map(l -> new Linea(l.cuentaNumero(), l.cuentaNombre(), l.descripcion(),
                                Money.format(l.cargo()), Money.format(l.abono())))
                        .toList());
    }
}
