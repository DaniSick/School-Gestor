package dev.ledgerflow.core.tipopoliza.adapter.in.web;

import dev.ledgerflow.core.tipopoliza.domain.TipoPoliza;
import io.swagger.v3.oas.annotations.media.Schema;

public record TipoPolizaView(long id, String tipo, @Schema(types = {"string", "null"}) String descripcion) {

    static TipoPolizaView of(TipoPoliza tipo) {
        return new TipoPolizaView(tipo.id(), tipo.tipo(), tipo.descripcion());
    }
}
