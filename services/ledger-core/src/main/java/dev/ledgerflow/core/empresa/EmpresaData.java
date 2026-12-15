package dev.ledgerflow.core.empresa;

import dev.ledgerflow.core.support.FormInput;
import java.time.LocalDate;
import java.util.Locale;
import java.util.regex.Pattern;

/** Writable attributes of an empresa. */
record EmpresaData(String nombre, String razonSocial, String rfc, String direccion, String telefono, String email,
                   String representanteLegal, LocalDate fechaCreacion, boolean estatus) {

    /** Mexican RFC: 12 characters (legal entity) or 13 (individual). */
    private static final Pattern RFC = Pattern.compile("[A-ZÑ&]{3,4}\\d{6}[A-Z0-9]{2,3}");

    static EmpresaData from(FormInput input, boolean defaultEstatus) {
        return new EmpresaData(
                input.requiredString("nombre", 255),
                input.requiredString("razon_social", 255),
                rfc(input),
                input.requiredString("direccion", 255),
                input.requiredString("telefono", 30),
                input.requiredEmail("email", 255),
                input.requiredString("representante_legal", 255),
                input.requiredDate("fecha_creacion"),
                input.optionalBoolean("estatus", defaultEstatus));
    }

    private static String rfc(FormInput input) {
        String value = input.requiredString("rfc", 255);
        if (value == null) {
            return null;
        }
        String rfc = value.toUpperCase(Locale.ROOT);
        return RFC.matcher(rfc).matches() ? rfc : input.reject("rfc", "El formato del campo %s no es válido.");
    }
}
