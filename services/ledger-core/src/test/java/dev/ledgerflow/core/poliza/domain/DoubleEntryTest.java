package dev.ledgerflow.core.poliza.domain;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ledgerflow.core.shared.domain.ValidationErrors;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DoubleEntryTest {

    private static Map<String, List<String>> check(long[]... amounts) {
        ValidationErrors errors = new ValidationErrors();
        List<PolizaData.Linea> lineas = Arrays.stream(amounts).map(a -> new PolizaData.Linea(1L, null, a[0], a[1])).toList();
        DoubleEntry.check(new PolizaData(1L, "x", LocalDate.EPOCH, lineas), errors);
        return errors.fields();
    }

    @Test
    void balancedEntriesPass() {
        assertThat(check(new long[] {10, 0}, new long[] {20, 0}, new long[] {0, 30})).isEmpty();
    }

    @Test
    void totalsMustMatchToTheCent() {
        assertThat(check(new long[] {10_000, 0}, new long[] {0, 9_999})).containsOnlyKeys("lineas");
    }

    @Test
    void eachLineHasExactlyOneSide() {
        assertThat(check(new long[] {5, 5}, new long[] {0, 0}, new long[] {1, 0}, new long[] {0, 1}))
                .containsOnlyKeys("lineas.0.cargo", "lineas.1.cargo");
    }

    @Test
    void totalMustFitTheColumn() {
        long max = 999_999_999_999_999L;
        assertThat(check(new long[] {max, 0}, new long[] {0, max})).isEmpty();
        assertThat(check(new long[] {max, 0}, new long[] {1, 0}, new long[] {0, max}, new long[] {0, 1}))
                .containsOnlyKeys("lineas");
    }
}
