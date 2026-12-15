package dev.ledgerflow.core.poliza.adapter.in.web;

import dev.ledgerflow.core.poliza.domain.PolizaHeader;
import dev.ledgerflow.core.shared.domain.Money;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

/** Header of a journal entry. */
public record PolizaSummary(
        long id,
        LocalDate fecha,
        String descripcion,
        @Schema(example = "1500.50") String totalCargos,
        @Schema(example = "1500.50") String totalAbonos,
        boolean finalizado,
        Tipo tipo) {

    /** Same JSON as the journal type endpoints, hence the shared schema name. */
    @Schema(name = "TipoPolizaView")
    public record Tipo(long id, String tipo, @Schema(types = {"string", "null"}) String descripcion) {
    }

    static PolizaSummary of(PolizaHeader p) {
        return new PolizaSummary(p.id(), p.fecha(), p.descripcion(), Money.format(p.totalCargos()),
                Money.format(p.totalAbonos()), p.finalizado(),
                new Tipo(p.tipo().id(), p.tipo().tipo(), p.tipo().descripcion()));
    }
}
