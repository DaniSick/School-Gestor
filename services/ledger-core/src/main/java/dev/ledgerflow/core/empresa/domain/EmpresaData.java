package dev.ledgerflow.core.empresa.domain;

import java.time.LocalDate;

/** Attributes of an empresa. {@code estatus} is null when whoever submits them does not specify it. */
public record EmpresaData(String nombre, String razonSocial, Rfc rfc, String direccion, String telefono, String email,
                          String representanteLegal, LocalDate fechaCreacion, Boolean estatus) {

    public EmpresaData withDefaultEstatus(boolean value) {
        return estatus != null ? this
                : new EmpresaData(nombre, razonSocial, rfc, direccion, telefono, email, representanteLegal, fechaCreacion, value);
    }
}
