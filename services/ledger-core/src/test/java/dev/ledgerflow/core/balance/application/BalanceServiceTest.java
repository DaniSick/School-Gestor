package dev.ledgerflow.core.balance.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ledgerflow.core.fakes.InMemoryBooks;
import dev.ledgerflow.core.shared.domain.NotFoundException;
import org.junit.jupiter.api.Test;

class BalanceServiceTest {

    private final InMemoryBooks books = new InMemoryBooks();

    @Test
    void rebuildRepairsDriftOfOneEmpresaOnly() {
        long empresa = books.empresa("Acme");
        long otra = books.empresa("Otra");
        books.post(empresa, "1102", "1101", 7_525);
        for (String numero : new String[] {"1102", "1100", "1200"}) {
            books.corruptBalance(empresa, numero, 99_900);
        }
        books.corruptBalance(otra, "1200", 99_900);

        books.balances.rebuild(empresa);

        assertThat(books.saldo(empresa, "1102")).isEqualTo("7525/0");
        assertThat(books.saldo(empresa, "1100")).isEqualTo("7525/7525");
        assertThat(books.saldo(empresa, "1200")).isEqualTo("0/0");
        assertThat(books.saldo(otra, "1200")).isEqualTo("99900/0");
    }

    @Test
    void unknownEmpresaIsNotFound() {
        assertThatThrownBy(() -> books.balances.rebuild(99)).isInstanceOf(NotFoundException.class);
    }
}
