package dev.ledgerflow.core.empresa;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.time.LocalDate;

/** Documents the request body; values are read and validated by {@link EmpresaData#from}. */
public record EmpresaRequest(
        @Schema(requiredMode = RequiredMode.REQUIRED, maxLength = 255, description = "Unique") String nombre,
        @Schema(requiredMode = RequiredMode.REQUIRED, maxLength = 255) @JsonProperty("razon_social") String razonSocial,
        @Schema(requiredMode = RequiredMode.REQUIRED, example = "ACM010101AB1",
                description = "Mexican tax id, unique. Trimmed and converted to upper case.") String rfc,
        @Schema(requiredMode = RequiredMode.REQUIRED, maxLength = 255) String direccion,
        @Schema(requiredMode = RequiredMode.REQUIRED, maxLength = 30) String telefono,
        @Schema(requiredMode = RequiredMode.REQUIRED, maxLength = 255, format = "email") String email,
        @Schema(requiredMode = RequiredMode.REQUIRED, maxLength = 255)
        @JsonProperty("representante_legal") String representanteLegal,
        @Schema(requiredMode = RequiredMode.REQUIRED) @JsonProperty("fecha_creacion") LocalDate fechaCreacion,
        @Schema(description = "When omitted: true on create, unchanged on update") Boolean estatus) {
}
