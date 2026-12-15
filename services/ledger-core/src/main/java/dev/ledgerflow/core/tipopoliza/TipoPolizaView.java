package dev.ledgerflow.core.tipopoliza;

import io.swagger.v3.oas.annotations.media.Schema;

public record TipoPolizaView(long id, String tipo, @Schema(types = {"string", "null"}) String descripcion) {
}
