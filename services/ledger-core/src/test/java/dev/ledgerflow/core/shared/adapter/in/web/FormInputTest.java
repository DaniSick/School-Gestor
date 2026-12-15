package dev.ledgerflow.core.shared.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class FormInputTest {

    private static FormInput input(Object value) {
        return FormInput.of(Collections.singletonMap("f", value));
    }

    static Stream<Arguments> amounts() {
        return Stream.of(
                Arguments.of("10", 1000), Arguments.of(" 10.5 ", 1050), Arguments.of(".5", 50),
                Arguments.of(10, 1000), Arguments.of(new BigDecimal("10.500"), 1050), Arguments.of(new BigDecimal("1E+2"), 10_000),
                Arguments.of("9999999999999.99", 999_999_999_999_999L));
    }

    @ParameterizedTest
    @MethodSource("amounts")
    void readsAmounts(Object value, long expected) {
        assertThat(input(value).requiredCents("f")).isEqualTo(expected);
    }

    static Stream<Object> badAmounts() {
        return Stream.of("", "abc", ".", "1e5", "1,000.00", "-0.01", "0.001", "1.000", "10000000000000", "1".repeat(1000),
                new BigDecimal("1E+999999999"), new BigDecimal("1E-999999999"), true, List.of());
    }

    @ParameterizedTest
    @MethodSource("badAmounts")
    void rejectsBadAmounts(Object value) {
        FormInput input = input(value);
        assertThat(input.requiredCents("f")).isNull();
        assertThat(input.submit(null).errors().fields().get("f")).hasSize(1);
    }

    @Test
    void readsIntegersSentAsNumbersOrStrings() {
        assertThat(input("12").requiredId("f")).isEqualTo(12);
        assertThat(input(12L).requiredId("f")).isEqualTo(12);
        assertThat(input("").optionalId("f")).isNull();
        for (Object bad : new Object[] {"1.0", "x", new BigDecimal("1.5"), BigInteger.TWO.pow(70), "9".repeat(19)}) {
            FormInput input = input(bad);
            assertThat(input.requiredId("f")).isNull();
            assertThat(input.submit(null).errors().isEmpty()).isFalse();
        }
    }

    @Test
    void stringsAreTrimmedAndMeasuredInCharacters() {
        assertThat(input("  a b ").requiredString("f", 3)).isEqualTo("a b");
        assertThat(input("😀😀").requiredString("f", 2)).isEqualTo("😀😀");
        assertThat(input("   ").optionalString("f", 3)).isNull();
        for (Object bad : new Object[] {"abcd", 123, "a\0b"}) {
            FormInput input = input(bad);
            assertThat(input.requiredString("f", 3)).isNull();
            assertThat(input.submit(null).errors().isEmpty()).isFalse();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-02-30", "2026-1-1", "01/01/2026", "2026-01-01T00:00", "x", "+12345-01-01", "-0044-03-15", "0000-01-01", "0999-12-31"})
    void rejectsDatesThatAreNotIso(String value) {
        FormInput input = input(value);
        assertThat(input.requiredDate("f")).isNull();
        assertThat(input.submit(null).errors().fields()).containsKey("f");
    }

    @Test
    void booleansFollowLaravel() {
        for (Object yes : new Object[] {true, 1, "1", "true"}) {
            assertThat(input(yes).optionalBoolean("f")).isTrue();
        }
        assertThat(input(0).optionalBoolean("f")).isFalse();
        assertThat(FormInput.of(Map.of()).optionalBoolean("f")).isNull();
        FormInput missing = input(null);
        missing.optionalBoolean("f");
        assertThat(missing.submit(null).errors().isEmpty()).isFalse();
    }

    @Test
    void nestedErrorsUseDotPaths() {
        FormInput input = FormInput.of(Map.of("lineas", Arrays.asList(Map.of("cargo", "1"), null)));
        input.requiredList("lineas", 1, 5, "few").forEach(item -> item.requiredCents("cargo"));
        assertThat(input.submit(null).errors().fields()).containsOnlyKeys("lineas.1.cargo");
    }

    @Test
    void listsMustBeNonEmptyArraysWithinLimits() {
        for (Object bad : new Object[] {Map.of("0", Map.of()), "x", List.of(), null, List.of(1, 2, 3)}) {
            FormInput input = input(bad);
            assertThat(input.requiredList("f", 1, 2, "few")).isEmpty();
            assertThat(input.submit(null).errors().fields()).containsOnlyKeys("f");
        }
    }
}
