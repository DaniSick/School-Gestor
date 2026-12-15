package dev.ledgerflow.core.tipopoliza.application;

import static dev.ledgerflow.core.fakes.Rejections.rejected;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ledgerflow.core.fakes.InMemoryBooks;
import dev.ledgerflow.core.shared.domain.ConflictException;
import dev.ledgerflow.core.shared.domain.NotFoundException;
import dev.ledgerflow.core.shared.domain.Submission;
import dev.ledgerflow.core.tipopoliza.application.port.in.TipoPolizaCommand;
import org.junit.jupiter.api.Test;

class TipoPolizaServiceTest {

    private final InMemoryBooks books = new InMemoryBooks();
    private final long empresa = books.empresa("Acme");

    @Test
    void tipoIsUniquePerEmpresaButCanKeepItsOwn() {
        assertThat(rejected(() -> books.tipos.create(empresa, Submission.of(new TipoPolizaCommand("Dr", null, false)))))
                .containsOnlyKeys("tipo");
        long dr = books.tipo(empresa, "Dr");
        assertThat(books.tipos.update(empresa, dr, Submission.of(new TipoPolizaCommand("Dr", null, true))).descripcion())
                .as("not submitted, so kept").isEqualTo("Diario");
        assertThat(books.tipos.update(empresa, dr, Submission.of(new TipoPolizaCommand("Dr", null, false))).descripcion())
                .isNull();
    }

    @Test
    void inUseCannotBeDeleted() {
        books.post(empresa, "1101", "1102", 100);
        assertThatThrownBy(() -> books.tipos.delete(empresa, books.tipo(empresa, "Dr"))).isInstanceOf(ConflictException.class);
        books.tipos.delete(empresa, books.tipo(empresa, "Eg"));
        assertThat(books.tipos.list(empresa)).hasSize(2);
    }

    @Test
    void typesOfAnotherEmpresaDoNotExist() {
        long ajeno = books.tipo(books.empresa("Otra"), "Dr");
        assertThat(books.tipos.belongsTo(empresa, ajeno)).isFalse();
        assertThatThrownBy(() -> books.tipos.delete(empresa, ajeno)).isInstanceOf(NotFoundException.class);
    }
}
