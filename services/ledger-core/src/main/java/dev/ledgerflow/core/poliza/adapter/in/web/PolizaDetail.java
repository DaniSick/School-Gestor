package dev.ledgerflow.core.poliza.adapter.in.web;

import dev.ledgerflow.core.poliza.domain.Poliza;
import dev.ledgerflow.core.shared.domain.Money;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

/** Journal entry with its lines in posting order. */
public record PolizaDetail(
        long id,
        LocalDate fecha,
        String descripcion,
        @Schema(example = "1500.50") String totalCargos,
        @Schema(example = "1500.50") String totalAbonos,
        boolean finalizado,
        PolizaSummary.Tipo tipo,
        List<Linea> lineas) {

    @Schema(name = "PolizaLinea")
    public record Linea(
            long id,
            @Schema(types = {"string", "null"}) String descripcion,
            @Schema(example = "1500.50") String cargo,
            @Schema(example = "0.00") String abono,
            Cuenta cuenta) {
    }

    /** Same JSON as the account options endpoint, hence the shared schema name. */
    @Schema(name = "CuentaOption")
    public record Cuenta(long id, String numero, String nombre) {
    }

    static PolizaDetail of(Poliza poliza) {
        PolizaSummary p = PolizaSummary.of(poliza.header());
        List<Linea> lineas = poliza.lineas().stream()
                .map(l -> new Linea(l.id(), l.descripcion(), Money.format(l.cargo()), Money.format(l.abono()),
                        new Cuenta(l.cuenta().id(), l.cuenta().numero(), l.cuenta().nombre())))
                .toList();
        return new PolizaDetail(p.id(), p.fecha(), p.descripcion(), p.totalCargos(), p.totalAbonos(), p.finalizado(),
                p.tipo(), lineas);
    }
}
