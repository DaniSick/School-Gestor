package dev.ledgerflow.core.poliza;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.time.LocalDate;
import java.util.List;

/** Documents the request body; values are read and validated by {@link PolizaData#from}. */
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
}
