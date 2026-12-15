package dev.ledgerflow.core.empresa;

import java.time.LocalDate;

public record EmpresaView(long id, String nombre, String razonSocial, String rfc, String direccion, String telefono,
                          String email, String representanteLegal, LocalDate fechaCreacion, boolean estatus) {
}
