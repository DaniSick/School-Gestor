package dev.ledgerflow.core.empresa.application;

import static dev.ledgerflow.core.fakes.InMemoryBooks.empresaData;
import static dev.ledgerflow.core.fakes.Rejections.rejected;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ledgerflow.core.empresa.domain.Empresa;
import dev.ledgerflow.core.empresa.domain.EmpresaData;
import dev.ledgerflow.core.empresa.domain.Rfc;
import dev.ledgerflow.core.fakes.InMemoryBooks;
import dev.ledgerflow.core.shared.domain.EmpresaScope;
import dev.ledgerflow.core.shared.domain.NotFoundException;
import dev.ledgerflow.core.shared.domain.PageRequest;
import dev.ledgerflow.core.shared.domain.Submission;
import dev.ledgerflow.core.shared.domain.ValidationErrors;
import dev.ledgerflow.core.tipopoliza.domain.TipoPoliza;
import java.util.List;
import org.junit.jupiter.api.Test;

class EmpresaServiceTest {

    private final InMemoryBooks books = new InMemoryBooks();

    @Test
    void newEmpresaIsActiveAndComesWithChartAndJournalTypes() {
        Empresa empresa = books.empresas.create(Submission.of(empresaData("Acme", "ACM010101AB1")));
        assertThat(empresa.data().estatus()).isTrue();
        assertThat(books.cuentas.list(empresa.id())).hasSize(9);
        assertThat(books.tipos.list(empresa.id())).extracting(TipoPoliza::tipo).containsExactly("Dr", "Eg", "Ig");
        assertThat(books.audited).containsExactly("empresa.create");
    }

    @Test
    void takenValuesAreReportedTogetherWithTheProblemsOfTheForm() {
        books.empresas.create(Submission.of(empresaData("Acme", "ACM010101AB1")));
        ValidationErrors errors = new ValidationErrors();
        errors.add("email", "malformed");

        assertThat(rejected(() -> books.empresas.create(new Submission<>(empresaData("Acme", "ACM010101AB1"), errors))))
                .containsOnlyKeys("email", "nombre", "rfc");
        assertThat(books.empresas.page(EmpresaScope.every(), new PageRequest(1, 20)).total()).isEqualTo(1);
    }

    @Test
    void updateKeepsOwnValuesAndUnspecifiedEstatus() {
        EmpresaData inactive = empresaData("Acme", "ACM010101AB1").withDefaultEstatus(false);
        long id = books.empresas.create(Submission.of(inactive)).id();
        assertThat(books.empresas.update(id, Submission.of(empresaData("Acme", "ACM010101AB1"))).data().estatus()).isFalse();
    }

    @Test
    void missingEmpresaWinsOverInvalidData() {
        ValidationErrors errors = new ValidationErrors();
        errors.add("nombre", "required");
        Submission<EmpresaData> invalid = new Submission<>(empresaData(null, "ACM010101AB1"), errors);
        assertThatThrownBy(() -> books.empresas.update(99, invalid)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> books.empresas.delete(99)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> books.empresas.requireExists(99)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void rfcIsNormalizedAndChecked() {
        assertThat(Rfc.parse("  ña&010101ab1 ")).contains(new Rfc("ÑA&010101AB1"));
        assertThat(Rfc.parse("XAXX010101000")).isPresent();
        for (String bad : List.of("bad", "AB010101AB1", "ACM0101AB1", "ACM010101A", "ACM010101AB12", "")) {
            assertThat(Rfc.parse(bad)).as(bad).isEmpty();
        }
    }
}
