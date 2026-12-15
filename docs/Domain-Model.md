# Domain model

The UI and the database use Spanish accounting terms (the target users are Mexican accountants).
This page maps them to English.

| Term (code) | English | Meaning |
|---|---|---|
| `Empresa` | Company | A legal entity with its own books. Identified by its RFC (Mexican tax ID). |
| `Cuenta` | Account | Entry in the chart of accounts. Hierarchical. |
| `acumulativa` | Summary account | Groups sub-accounts; never receives movements directly. |
| `detalle` | Detail account | Leaf account; the only kind that can receive movements. |
| `cargo` / `abono` (`haber`) | Debit / credit | The two sides of a movement. |
| `TipoPoliza` | Journal type | e.g. `Ig` income, `Eg` expense, `Dr` general journal. |
| `ContenedorPoliza` (*póliza*) | Journal entry | Header (date, type, description) + lines. |
| `LineaPoliza` | Journal line | One debit **or** one credit on one detail account. |
| Balanza de comprobación | Trial balance | Debits/credits per account for a period, plus balance. |
| Libro diario | General journal | All entries of a period in chronological order. |

```mermaid
erDiagram
    EMPRESA ||--o{ CUENTA : has
    EMPRESA ||--o{ TIPO_POLIZA : defines
    EMPRESA ||--o{ CONTENEDOR_POLIZA : posts
    CUENTA ||--o{ CUENTA : "parent of"
    TIPO_POLIZA ||--o{ CONTENEDOR_POLIZA : classifies
    CONTENEDOR_POLIZA ||--|{ LINEA_POLIZA : contains
    CUENTA ||--o{ LINEA_POLIZA : "receives"
```

## Balances

`cuentas.cargo` / `cuentas.haber` are denormalized totals (own movements + all descendants) owned by the
`balance` feature of the Java core. They can always be rebuilt from the journal:

```bash
php artisan ledger:recalculate-balances          # all companies
php artisan ledger:recalculate-balances 3        # one company
```

Run it once after upgrading from the Livewire version, whose entry editing did not reverse balances.

## Business rules (enforced by the Java core)

1. **Company isolation** — every nested URL (`/empresas/{empresa}/…`) only resolves records of that
   company; accounts, journal types and entries of another company return 404.
2. **Double entry** — an entry needs at least two lines; each line has exactly one non-zero side;
   total debits must equal total credits (compared in integer cents).
3. **Only detail accounts of the same company** can receive movements.
4. **Account numbers are unique per company** (not globally).
5. **Hierarchy** — a parent must be a summary account of the same company; an account cannot become
   a descendant of itself.
6. **Balances roll up** — posting a line adds to the account *and every ancestor*
   (`cuentas.cargo` / `cuentas.haber`). Editing an entry first reverses its previous lines.
   Everything happens in one database transaction.
7. **Protected history** — posted entries are corrected by editing, never deleted (there is no delete
   endpoint); accounts (or branches) with movements and journal types in use cannot be deleted; a summary
   account with sub-accounts cannot become a detail account.
8. **New companies** start with a base chart of accounts and the `Ig`/`Eg`/`Dr` journal types.
9. **Re-parenting** an account rebuilds the company's balances so amounts move to the new ancestors.
