package dev.ledgerflow.core.empresa.application.port.in;

import dev.ledgerflow.core.empresa.domain.Empresa;
import dev.ledgerflow.core.empresa.domain.EmpresaData;
import dev.ledgerflow.core.empresa.domain.EmpresaOption;
import dev.ledgerflow.core.shared.domain.EmpresaScope;
import dev.ledgerflow.core.shared.domain.Page;
import dev.ledgerflow.core.shared.domain.PageRequest;
import dev.ledgerflow.core.shared.domain.Submission;
import java.util.List;

public interface ManageEmpresas {

    Page<Empresa> page(EmpresaScope scope, PageRequest page);

    List<EmpresaOption> options(EmpresaScope scope);

    Empresa get(long id);

    /** Creates the empresa with its default journal types and chart of accounts. */
    Empresa create(Submission<EmpresaData> submission);

    Empresa update(long id, Submission<EmpresaData> submission);

    /** Deletes the empresa and all its accounts, journal types and entries. */
    void delete(long id);
}
