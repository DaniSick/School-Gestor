package dev.ledgerflow.core.cuenta;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;

/** Documents the request body; values are read and validated by {@link CuentaService}. */
public record CuentaRequest(
        @Schema(requiredMode = RequiredMode.REQUIRED, maxLength = 30, description = "Unique within the company") String numero,
        @Schema(requiredMode = RequiredMode.REQUIRED, maxLength = 255) String nombre,
        @Schema(requiredMode = RequiredMode.REQUIRED, allowableValues = {"acumulativa", "detalle"}) String tipo,
        @Schema(types = {"integer", "null"}, format = "int64",
                description = "Summary account of the same company; null for a root account. Unchanged when omitted on update.")
        @JsonProperty("parent_id") Long parentId) {
}
