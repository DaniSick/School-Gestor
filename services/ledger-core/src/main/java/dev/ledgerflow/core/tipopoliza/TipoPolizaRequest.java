package dev.ledgerflow.core.tipopoliza;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;

/** Documents the request body; values are read and validated by {@link TipoPolizaService}. */
public record TipoPolizaRequest(
        @Schema(requiredMode = RequiredMode.REQUIRED, maxLength = 20, example = "Dr",
                description = "Unique within the company") String tipo,
        @Schema(types = {"string", "null"}, maxLength = 255, description = "Unchanged when omitted on update")
        String descripcion) {
}
