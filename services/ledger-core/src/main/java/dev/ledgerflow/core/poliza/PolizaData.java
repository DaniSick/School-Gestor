package dev.ledgerflow.core.poliza;

import dev.ledgerflow.core.support.FormInput;
import dev.ledgerflow.core.support.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.LongPredicate;

/** Validated journal entry. */
record PolizaData(long tipoPolizaId, String descripcion, LocalDate fecha, List<LineaData> lineas) {

    static final int MIN_LINES = 2;
    static final int MAX_LINES = 500;

    /**
     * @param tipoExists     whether a journal type belongs to the empresa
     * @param detailAccounts subset of the given account ids that are detail accounts of the empresa
     */
    static PolizaData from(Map<String, Object> body, LongPredicate tipoExists,
                           Function<Collection<Long>, Set<Long>> detailAccounts) {
        FormInput input = FormInput.of(body);

        Long tipoId = tipo(input, tipoExists);
        String descripcion = input.requiredString("descripcion", 255);
        LocalDate fecha = input.requiredDate("fecha");
        List<LineaData> lineas = lineas(input, detailAccounts);
        input.errors().throwIfAny();

        DoubleEntry.check(lineas, input.errors());
        input.errors().throwIfAny();
        return new PolizaData(tipoId, descripcion, fecha, lineas);
    }

    private static Long tipo(FormInput input, LongPredicate exists) {
        if (input.missing("tipo_poliza_id")) {
            return input.reject("tipo_poliza_id", "Debe seleccionar un tipo de póliza.");
        }
        Long id = input.requiredId("tipo_poliza_id");
        return id == null || exists.test(id)
                ? id
                : input.reject("tipo_poliza_id", "El campo %s seleccionado no es válido.");
    }

    /** Only meaningful when no errors were recorded: lines with errors are left out. */
    private static List<LineaData> lineas(FormInput input, Function<Collection<Long>, Set<Long>> detailAccounts) {
        List<FormInput> rows = input.requiredList("lineas", MIN_LINES, MAX_LINES,
                "Una póliza necesita al menos dos líneas (cargo y abono).");

        Map<FormInput, Long> cuentaIds = new LinkedHashMap<>();
        for (FormInput row : rows) {
            Long id = row.requiredId("cuenta_id");
            if (id != null) {
                cuentaIds.put(row, id);
            }
        }
        Set<Long> usable = detailAccounts.apply(Set.copyOf(cuentaIds.values()));

        List<LineaData> lineas = new ArrayList<>(rows.size());
        for (FormInput row : rows) {
            Long cuentaId = cuentaIds.get(row);
            if (cuentaId != null && !usable.contains(cuentaId)) {
                row.reject("cuenta_id", "La cuenta debe ser de detalle y pertenecer a la empresa.");
            }
            String descripcion = row.optionalString("descripcion", 500);
            BigDecimal cargo = row.requiredAmount("cargo");
            BigDecimal abono = row.requiredAmount("abono");
            if (cuentaId != null && cargo != null && abono != null) {
                lineas.add(new LineaData(cuentaId, descripcion, Money.toCents(cargo), Money.toCents(abono)));
            }
        }
        return lineas;
    }
}
