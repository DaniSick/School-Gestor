package dev.ledgerflow.core.shared.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Money helpers. Arithmetic is done in integer cents ({@code long}) or exact {@link BigDecimal}s;
 * amounts leave the service as strings with 2 decimals.
 */
public final class Money {

    /** Largest amount a {@code decimal(15,2)} column can hold. */
    public static final BigDecimal MAX = new BigDecimal("9999999999999.99");

    private Money() {
    }

    public static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    public static String format(BigDecimal value) {
        return nz(value).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    public static String format(long cents) {
        return fromCents(cents).toPlainString();
    }

    /** Exact conversion; throws {@link ArithmeticException} when the amount has fractions of a cent. */
    public static long toCents(BigDecimal value) {
        return nz(value).movePointRight(2).longValueExact();
    }

    public static BigDecimal fromCents(long cents) {
        return BigDecimal.valueOf(cents, 2);
    }
}
