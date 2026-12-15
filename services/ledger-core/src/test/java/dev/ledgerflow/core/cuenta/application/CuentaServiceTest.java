package dev.ledgerflow.core.cuenta.application;

import static dev.ledgerflow.core.fakes.Rejections.rejected;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ledgerflow.core.cuenta.application.port.in.CuentaCommand;
import dev.ledgerflow.core.cuenta.domain.Cuenta;
import dev.ledgerflow.core.cuenta.domain.CuentaData;
import dev.ledgerflow.core.cuenta.domain.TipoCuenta;
import dev.ledgerflow.core.fakes.InMemoryBooks;
import dev.ledgerflow.core.shared.domain.ConflictException;
import dev.ledgerflow.core.shared.domain.NotFoundException;
import dev.ledgerflow.core.shared.domain.Submission;
import org.junit.jupiter.api.Test;

class CuentaServiceTest {

    private final InMemoryBooks books = new InMemoryBooks();
    private final long empresa = books.empresa("Acme");

    private static Submission<CuentaCommand> data(Long parentId, String numero, TipoCuenta tipo) {
        return Submission.of(new CuentaCommand(new CuentaData(parentId, numero, "X", tipo), false));
    }

    private static Submission<CuentaCommand> keepingParent(String numero, TipoCuenta tipo) {
        return Submission.of(new CuentaCommand(new CuentaData(null, numero, "X", tipo), true));
    }

    private long id(String numero) {
        return books.cuenta(empresa, numero).id();
    }

    @Test
    void numeroIsUniquePerEmpresa() {
        long other = books.empresa("Otra");
        books.cuentas.create(other, data(null, "1999", TipoCuenta.DETALLE));
        books.cuentas.create(empresa, data(null, "1999", TipoCuenta.DETALLE));
        assertThat(rejected(() -> books.cuentas.create(empresa, data(null, "1999", TipoCuenta.DETALLE)))).containsOnlyKeys("numero");
    }

    @Test
    void parentMustBeASummaryAccountOfTheEmpresa() {
        long ajena = books.cuenta(books.empresa("Otra"), "1100").id();
        for (long parent : new long[] {ajena, id("1101"), 999}) {
            assertThat(rejected(() -> books.cuentas.create(empresa, data(parent, "9", TipoCuenta.DETALLE))))
                    .containsOnlyKeys("parent_id");
        }
    }

    @Test
    void cyclesAreRejected() {
        long hija = books.cuentas.create(empresa, data(id("1100"), "1150", TipoCuenta.ACUMULATIVA)).id();
        for (long parent : new long[] {id("1100"), hija}) {
            assertThat(rejected(() -> books.cuentas.update(empresa, id("1100"), data(parent, "1100", TipoCuenta.ACUMULATIVA)))
                    .get("parent_id")).containsExactly("Una cuenta no puede depender de sí misma ni de sus subcuentas.");
        }
    }

    @Test
    void reparentingMovesBalances() {
        books.post(empresa, "1102", "1301", 25_000);
        books.cuentas.update(empresa, id("1102"), data(id("1200"), "1102", TipoCuenta.DETALLE));
        assertThat(books.saldo(empresa, "1100")).isEqualTo("0/0");
        assertThat(books.saldo(empresa, "1200")).isEqualTo("25000/0");
    }

    @Test
    void unspecifiedParentIsKept() {
        Cuenta updated = books.cuentas.update(empresa, id("1102"), keepingParent("1103", TipoCuenta.DETALLE));
        assertThat(updated.data().parentId()).isEqualTo(id("1100"));
        assertThat(books.audited).endsWith("cuenta.update").doesNotContain("balances.recalculate");
    }

    @Test
    void tipoIsFrozenByMovementsAndChildren() {
        assertThatThrownBy(() -> books.cuentas.update(empresa, id("1100"), keepingParent("1100", TipoCuenta.DETALLE)))
                .isInstanceOf(ConflictException.class).hasMessageContaining("subcuentas");
        books.post(empresa, "1101", "1102", 100);
        assertThatThrownBy(() -> books.cuentas.update(empresa, id("1101"), keepingParent("1101", TipoCuenta.ACUMULATIVA)))
                .isInstanceOf(ConflictException.class).hasMessageContaining("movimientos");
    }

    @Test
    void onlyBranchesWithoutMovementsAreDeleted() {
        books.post(empresa, "1101", "1102", 100);
        assertThatThrownBy(() -> books.cuentas.delete(empresa, id("1100"))).isInstanceOf(ConflictException.class);
        books.cuentas.delete(empresa, id("1300"));
        assertThat(books.cuentas.list(empresa)).hasSize(6);
    }

    @Test
    void accountsOfAnotherEmpresaDoNotExist() {
        long ajena = books.cuenta(books.empresa("Otra"), "1301").id();
        assertThatThrownBy(() -> books.cuentas.get(empresa, ajena)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> books.cuentas.delete(empresa, ajena)).isInstanceOf(NotFoundException.class);
    }
}
