package dev.ledgerflow.core.cuenta.adapter.in.web;

import dev.ledgerflow.core.cuenta.domain.Cuenta;
import dev.ledgerflow.core.cuenta.domain.CuentaData;
import dev.ledgerflow.core.shared.domain.Money;
import io.swagger.v3.oas.annotations.media.Schema;

public record CuentaView(
        long id,
        @Schema(types = {"integer", "null"}, format = "int64") Long parentId,
        String numero,
        String nombre,
        @Schema(allowableValues = {"acumulativa", "detalle"}) String tipo,
        @Schema(example = "1500.50", description = "Debits of the account and all its descendants") String cargo,
        @Schema(example = "1500.50", description = "Credits of the account and all its descendants") String haber) {

    static CuentaView of(Cuenta cuenta) {
        CuentaData d = cuenta.data();
        return new CuentaView(cuenta.id(), d.parentId(), d.numero(), d.nombre(), d.tipo().value(),
                Money.format(cuenta.cargo()), Money.format(cuenta.haber()));
    }
}
