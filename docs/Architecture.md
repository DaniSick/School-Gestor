# Architecture

## Overview

```mermaid
flowchart LR
    U[Browser<br/>React + TypeScript] -- Inertia --> L[Laravel<br/>web layer]
    L -- "REST + service token" --> J[ledger-core<br/>Spring Boot]
    L -- users, sessions --> DB[(PostgreSQL / MySQL)]
    J -- accounting --> DB
```

| Part | Language | Responsible for |
|---|---|---|
| UI (`resources/js`) | TypeScript | Screens, built with atomic design |
| Web layer (`app`) | PHP | Sign-in, users, sessions, choosing the page and its data |
| Accounting core (`services/ledger-core`) | Java | Every accounting rule, its tables, balances and reports |

There is no public API: the browser talks only to Laravel, and the Java service is reachable only inside
the Docker network.

## Request flow (example: posting a journal entry)

```mermaid
sequenceDiagram
    participant B as Browser
    participant L as Laravel (PolizaController)
    participant P as JournalEntries port → HttpJournalEntries
    participant J as ledger-core (PolizaService)
    participant D as Database
    B->>L: POST /empresas/1/polizas
    L->>P: create(1, form)
    P->>J: POST /api/v1/empresas/1/polizas
    alt invalid
        J-->>L: 400 with errors per field
        L-->>B: back to the form with those errors
    else valid
        J->>D: entry + lines + balances in one transaction
        J-->>L: 201
        L-->>B: redirect with a success message
    end
```

## Ports and adapters on both sides

* **PHP:** controllers depend on interfaces in `App\Ledger\Contracts`. `App\Ledger\Http` implements them
  and is the only code that knows there is an HTTP service behind. Failures become four exceptions, translated
  once in `bootstrap/app.php`.
* **Java:** hexagonal per feature, enforced with ArchUnit. See [Ledger core](Ledger-Core.md).
* **Contract:** `contracts/ledger-core.openapi.yaml` is tested from both sides.

## Key decisions

1. Inertia + React instead of a separate SPA ([ADR-0001](adr/0001-inertia-react.md)).
2. Java owns the accounting domain ([ADR-0005](adr/0005-java-accounting-core.md)).
3. PostgreSQL by default, MySQL supported, both tested ([ADR-0003](adr/0003-database-agnostic.md)).
4. Money as integer cents ([ADR-0004](adr/0004-money-in-cents.md)).
