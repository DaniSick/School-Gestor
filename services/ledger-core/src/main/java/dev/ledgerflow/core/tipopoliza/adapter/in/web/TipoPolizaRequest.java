package dev.ledgerflow.core.tipopoliza.adapter.in.web;

import dev.ledgerflow.core.shared.adapter.in.web.FormInput;
import dev.ledgerflow.core.shared.domain.Submission;
import dev.ledgerflow.core.tipopoliza.application.port.in.TipoPolizaCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.util.Map;

/** Request body. The record documents it; {@link #read} converts it, so malformed values are reported by field. */
public record TipoPolizaRequest(
        @Schema(requiredMode = RequiredMode.REQUIRED, maxLength = 20, example = "Dr",
                description = "Unique within the company") String tipo,
        @Schema(types = {"string", "null"}, maxLength = 255, description = "Unchanged when omitted on update")
        String descripcion) {

    static Submission<TipoPolizaCommand> read(Map<String, Object> body) {
        FormInput input = FormInput.of(body);
        return input.submit(new TipoPolizaCommand(
                input.requiredString("tipo", 20),
                input.optionalString("descripcion", 255),
                !input.has("descripcion")));
    }
}
