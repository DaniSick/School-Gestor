package dev.ledgerflow.core.report;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "ReportEmpresa")
public record Empresa(long id, String nombre, String rfc) {
}
