package dev.ledgerflow.core.cuenta.adapter.in.web;

import com.fasterxml.jackson.annotation.JsonProperty;
import dev.ledgerflow.core.cuenta.application.port.in.CuentaCommand;
import dev.ledgerflow.core.cuenta.domain.CuentaData;
import dev.ledgerflow.core.cuenta.domain.TipoCuenta;
import dev.ledgerflow.core.shared.adapter.in.web.FormInput;
import dev.ledgerflow.core.shared.domain.Submission;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.util.Map;

/** Request body. The record documents it; {@link #read} converts it, so malformed values are reported by field. */
public record CuentaRequest(
        @Schema(requiredMode = RequiredMode.REQUIRED, maxLength = 30, description = "Unique within the company") String numero,
        @Schema(requiredMode = RequiredMode.REQUIRED, maxLength = 255) String nombre,
        @Schema(requiredMode = RequiredMode.REQUIRED, allowableValues = {"acumulativa", "detalle"}) String tipo,
        @Schema(types = {"integer", "null"}, format = "int64",
                description = "Summary account of the same company; null for a root account. Unchanged when omitted on update.")
        @JsonProperty("parent_id") Long parentId) {

    static Submission<CuentaCommand> read(Map<String, Object> body) {
        FormInput input = FormInput.of(body);
        CuentaData data = new CuentaData(
                input.optionalId("parent_id"),
                input.requiredString("numero", 30),
                input.requiredString("nombre", 255),
                tipo(input));
        return input.submit(new CuentaCommand(data, !input.has("parent_id")));
    }

    private static TipoCuenta tipo(FormInput input) {
        String value = input.requiredString("tipo", 255);
        return value == null ? null
                : TipoCuenta.from(value).orElseGet(() -> input.reject("tipo", "El campo %s seleccionado no es válido."));
    }
}
