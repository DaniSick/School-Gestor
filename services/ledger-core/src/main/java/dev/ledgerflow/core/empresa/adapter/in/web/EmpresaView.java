package dev.ledgerflow.core.empresa.adapter.in.web;

import dev.ledgerflow.core.empresa.domain.Empresa;
import dev.ledgerflow.core.empresa.domain.EmpresaData;
import java.time.LocalDate;

public record EmpresaView(long id, String nombre, String razonSocial, String rfc, String direccion, String telefono,
                          String email, String representanteLegal, LocalDate fechaCreacion, boolean estatus) {

    static EmpresaView of(Empresa empresa) {
        EmpresaData d = empresa.data();
        return new EmpresaView(empresa.id(), d.nombre(), d.razonSocial(), d.rfc().value(), d.direccion(), d.telefono(),
                d.email(), d.representanteLegal(), d.fechaCreacion(), d.estatus());
    }
}
