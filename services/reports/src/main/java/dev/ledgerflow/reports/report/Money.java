package dev.ledgerflow.reports.report;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Money helpers: all amounts are carried as {@link BigDecimal} and serialized as strings with 2 decimals. */
public final class Money {

    private Money() {
    }

    public static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    public static String format(BigDecimal value) {
        return nz(value).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
