package dev.ledgerflow.core.poliza.adapter.in.web;

import com.fasterxml.jackson.annotation.JsonProperty;
import dev.ledgerflow.core.poliza.domain.PolizaData;
import dev.ledgerflow.core.shared.adapter.in.web.FormInput;
import dev.ledgerflow.core.shared.domain.Submission;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Request body. The record documents it; {@link #read} converts it, so malformed values are reported by field. */
public record PolizaRequest(
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Journal type of the same company")
        @JsonProperty("tipo_poliza_id") Long tipoPolizaId,
        @Schema(requiredMode = RequiredMode.REQUIRED, maxLength = 255) String descripcion,
        @Schema(requiredMode = RequiredMode.REQUIRED) LocalDate fecha,
        @ArraySchema(minItems = PolizaData.MIN_LINES, maxItems = PolizaData.MAX_LINES,
                arraySchema = @Schema(requiredMode = RequiredMode.REQUIRED,
                        description = "Each line has exactly one amount above zero; total cargo equals total abono"))
        List<Linea> lineas) {

    @Schema(name = "PolizaLineaRequest")
    public record Linea(
            @Schema(requiredMode = RequiredMode.REQUIRED, description = "Detail account of the same company")
            @JsonProperty("cuenta_id") Long cuentaId,
            @Schema(types = {"string", "null"}, maxLength = 500) String descripcion,
            @Schema(requiredMode = RequiredMode.REQUIRED, example = "1500.50",
                    description = "Amount with up to 2 decimals; a JSON number is accepted too") String cargo,
            @Schema(requiredMode = RequiredMode.REQUIRED, example = "0.00",
                    description = "Amount with up to 2 decimals; a JSON number is accepted too") String abono) {
    }

    static Submission<PolizaData> read(Map<String, Object> body) {
        FormInput input = FormInput.of(body);
        Long tipoPolizaId = input.missing("tipo_poliza_id")
                ? input.reject("tipo_poliza_id", "Debe seleccionar un tipo de póliza.")
                : input.requiredId("tipo_poliza_id");
        return input.submit(new PolizaData(
                tipoPolizaId,
                input.requiredString("descripcion", 255),
                input.requiredDate("fecha"),
                input.requiredList("lineas", PolizaData.MIN_LINES, PolizaData.MAX_LINES,
                                "Una póliza necesita al menos dos líneas (cargo y abono).").stream()
                        .map(PolizaRequest::linea)
                        .toList()));
    }

    private static PolizaData.Linea linea(FormInput row) {
        return new PolizaData.Linea(
                row.requiredId("cuenta_id"),
                row.optionalString("descripcion", 500),
                row.requiredCents("cargo"),
                row.requiredCents("abono"));
    }
}
