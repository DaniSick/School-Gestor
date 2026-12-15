package dev.ledgerflow.core.poliza;

import dev.ledgerflow.core.cuenta.CuentaOption;
import dev.ledgerflow.core.tipopoliza.TipoPolizaView;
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
        TipoPolizaView tipo,
        List<Linea> lineas) {

    @Schema(name = "PolizaLinea")
    public record Linea(
            long id,
            @Schema(types = {"string", "null"}) String descripcion,
            @Schema(example = "1500.50") String cargo,
            @Schema(example = "0.00") String abono,
            CuentaOption cuenta) {
    }

    static PolizaDetail of(PolizaSummary p, List<Linea> lineas) {
        return new PolizaDetail(p.id(), p.fecha(), p.descripcion(), p.totalCargos(), p.totalAbonos(), p.finalizado(),
                p.tipo(), lineas);
    }
}
