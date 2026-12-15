package dev.ledgerflow.core.cuenta;

import io.swagger.v3.oas.annotations.media.Schema;

public record CuentaView(
        long id,
        @Schema(types = {"integer", "null"}, format = "int64") Long parentId,
        String numero,
        String nombre,
        @Schema(allowableValues = {"acumulativa", "detalle"}) String tipo,
        @Schema(example = "1500.50", description = "Debits of the account and all its descendants") String cargo,
        @Schema(example = "1500.50", description = "Credits of the account and all its descendants") String haber) {
}
