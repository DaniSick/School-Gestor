package dev.ledgerflow.core.empresa.adapter.in.web;

import com.fasterxml.jackson.annotation.JsonProperty;
import dev.ledgerflow.core.empresa.domain.EmpresaData;
import dev.ledgerflow.core.empresa.domain.Rfc;
import dev.ledgerflow.core.shared.adapter.in.web.FormInput;
import dev.ledgerflow.core.shared.domain.Submission;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.time.LocalDate;
import java.util.Map;

/** Request body. The record documents it; {@link #read} converts it, so malformed values are reported by field. */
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

    static Submission<EmpresaData> read(Map<String, Object> body) {
        FormInput input = FormInput.of(body);
        return input.submit(new EmpresaData(
                input.requiredString("nombre", 255),
                input.requiredString("razon_social", 255),
                rfc(input),
                input.requiredString("direccion", 255),
                input.requiredString("telefono", 30),
                input.requiredEmail("email", 255),
                input.requiredString("representante_legal", 255),
                input.requiredDate("fecha_creacion"),
                input.optionalBoolean("estatus")));
    }

    private static Rfc rfc(FormInput input) {
        String value = input.requiredString("rfc", 255);
        return value == null ? null
                : Rfc.parse(value).orElseGet(() -> input.reject("rfc", "El formato del campo %s no es válido."));
    }
}
