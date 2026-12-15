package dev.ledgerflow.core.poliza.application;

import static dev.ledgerflow.core.fakes.Rejections.rejected;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ledgerflow.core.fakes.InMemoryBooks;
import dev.ledgerflow.core.poliza.domain.Poliza;
import dev.ledgerflow.core.poliza.domain.PolizaData;
import dev.ledgerflow.core.shared.domain.NotFoundException;
import dev.ledgerflow.core.shared.domain.Submission;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class PolizaServiceTest {

    private final InMemoryBooks books = new InMemoryBooks();
    private final long empresa = books.empresa("Acme");

    @Test
    void postingRollsUpToEveryAncestor() {
        books.post(empresa, "1102", "1101", 150_050);
        assertThat(books.saldo(empresa, "1102")).isEqualTo("150050/0");
        assertThat(books.saldo(empresa, "1101")).isEqualTo("0/150050");
        assertThat(books.saldo(empresa, "1100")).isEqualTo("150050/150050");
        assertThat(books.audited).endsWith("poliza.create");
    }

    @Test
    void editingReversesThePreviousLines() {
        long id = books.post(empresa, "1102", "1101", 10_000);
        Poliza edited = books.polizas.update(empresa, id, Submission.of(books.asiento(empresa, "1201", "1101", 4_000)));

        assertThat(edited.header().totalCargos()).isEqualTo(4_000);
        assertThat(books.saldo(empresa, "1102")).isEqualTo("0/0");
        assertThat(books.saldo(empresa, "1101")).isEqualTo("0/4000");
        assertThat(books.saldo(empresa, "1100")).isEqualTo("0/4000");
        assertThat(books.saldo(empresa, "1200")).isEqualTo("4000/0");
    }

    @Test
    void referencesMustBelongToTheEmpresa() {
        long otra = books.empresa("Otra");
        PolizaData ajena = books.asiento(otra, "1101", "1102", 100);
        assertThat(rejected(() -> books.polizas.create(empresa, Submission.of(ajena))))
                .containsOnlyKeys("tipo_poliza_id", "lineas.0.cuenta_id", "lineas.1.cuenta_id");
    }

    @Test
    void summaryAccountsDoNotReceiveMovements() {
        PolizaData data = books.asiento(empresa, "1100", "1102", 100);
        assertThat(rejected(() -> books.polizas.create(empresa, Submission.of(data)))).containsOnlyKeys("lineas.0.cuenta_id");
    }

    @Test
    void unbalancedEntryLeavesTheBooksUntouched() {
        PolizaData data = new PolizaData(books.tipo(empresa, "Dr"), "x", LocalDate.EPOCH, List.of(
                new PolizaData.Linea(books.cuenta(empresa, "1101").id(), null, 100L, 0L),
                new PolizaData.Linea(books.cuenta(empresa, "1102").id(), null, 0L, 99L)));
        assertThat(rejected(() -> books.polizas.create(empresa, Submission.of(data)))).containsOnlyKeys("lineas");
        assertThat(books.polizaCount()).isZero();
        assertThat(books.saldo(empresa, "1101")).isEqualTo("0/0");
        assertThat(books.audited).doesNotContain("poliza.create");
    }

    @Test
    void entriesOfAnotherEmpresaDoNotExist() {
        long id = books.post(empresa, "1101", "1102", 100);
        long otra = books.empresa("Otra");
        assertThatThrownBy(() -> books.polizas.get(otra, id)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> books.polizas.update(otra, id, Submission.of(books.asiento(otra, "1101", "1102", 1))))
                .isInstanceOf(NotFoundException.class);
    }
}
