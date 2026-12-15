package dev.ledgerflow.core.poliza;

import dev.ledgerflow.core.tipopoliza.TipoPolizaView;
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
        TipoPolizaView tipo) {
}
