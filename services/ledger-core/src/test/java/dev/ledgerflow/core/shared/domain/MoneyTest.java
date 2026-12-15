package dev.ledgerflow.core.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MoneyTest {

    @ParameterizedTest
    @CsvSource({"0,0", "0.01,1", "0.29,29", "1234.5,123450", "-12.34,-1234", "1.500,150", "9999999999999.99,999999999999999"})
    void convertsToExactCents(BigDecimal amount, long cents) {
        assertThat(Money.toCents(amount)).isEqualTo(cents);
        assertThat(Money.fromCents(cents)).isEqualByComparingTo(amount);
    }

    @Test
    void formatsWithTwoDecimals() {
        assertThat(Money.format(Money.fromCents(-5))).isEqualTo("-0.05");
        assertThat(Money.format(new BigDecimal("1E+3"))).isEqualTo("1000.00");
        assertThat(Money.format((BigDecimal) null)).isEqualTo("0.00");
        assertThat(Money.format(150_050L)).isEqualTo("1500.50");
    }

    @Test
    void refusesFractionsOfACent() {
        BigDecimal amount = new BigDecimal("0.001");
        assertThatThrownBy(() -> Money.toCents(amount)).isInstanceOf(ArithmeticException.class);
    }
}
