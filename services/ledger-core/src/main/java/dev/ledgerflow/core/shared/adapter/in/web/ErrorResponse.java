package dev.ledgerflow.core.shared.adapter.in.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.util.List;
import java.util.Map;

@Schema(description = "Body of every error")
public record ErrorResponse(
        @Schema(requiredMode = RequiredMode.REQUIRED, example = "validation_failed",
                description = "Stable code: validation_failed, invalid_body, invalid_parameter, invalid_range, unauthorized, "
                        + "not_found, empresa_not_found, method_not_allowed, conflict, not_acceptable, unsupported_media_type, internal_error")
        String error,
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Message for the end user, in Spanish")
        String message,
        @Schema(description = "Only for validation_failed: messages by field, keyed by dot path such as lineas.0.cargo")
        @JsonInclude(JsonInclude.Include.NON_NULL)
        Map<String, List<String>> fields) {

    public ErrorResponse(String error, String message) {
        this(error, message, null);
    }
}
