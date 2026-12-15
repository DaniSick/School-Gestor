package dev.ledgerflow.core.poliza;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ledgerflow.core.support.ValidationErrors;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DoubleEntryTest {

    private static Map<String, List<String>> check(long[]... amounts) {
        ValidationErrors errors = new ValidationErrors();
        DoubleEntry.check(java.util.Arrays.stream(amounts).map(a -> new LineaData(1, null, a[0], a[1])).toList(), errors);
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
