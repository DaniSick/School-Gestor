# Architecture

## Overview

```mermaid
flowchart LR
    U[Browser<br/>React + Inertia] -- HTML/JSON over HTTP --> L[Laravel 13<br/>web app]
    L -- SQL --> DB[(PostgreSQL / MySQL)]
    L -- HTTP + X-Service-Token --> R[Spring Boot<br/>reports service]
    R -- read-only SQL --> DB
```

* **Laravel** owns authentication, sessions, validation and every write to the database.
* **React (via Inertia)** renders the UI. There is no separate REST API for the UI: controllers return
  Inertia responses (`Inertia::render('Page', props)`) and the client swaps pages without full reloads.
* **Spring Boot reports service** computes reports and renders PDFs. It only *reads* the database and is
  reachable only from inside the Docker network, authenticated with a shared service token.

## Request flow (example: posting a journal entry)

```mermaid
sequenceDiagram
    participant B as Browser (Polizas/Form)
    participant R as PolizaRequest
    participant C as PolizaController
    participant S as PolizaService
    participant D as Database
    B->>C: POST /empresas/{empresa}/polizas
    Note over C: scopeBindings() resolves {empresa}
    C->>R: validate (company-scoped rules, double-entry checks)
    R-->>B: 302 back with errors (if invalid)
    C->>S: create(empresa, data)
    S->>D: BEGIN; insert entry + lines; update balances (+ ancestors); COMMIT
    C-->>B: 302 to index with flash message
```

## Backend layering

| Layer | Responsibility | Location |
|---|---|---|
| Routes | URL → controller, company scoping | `routes/web.php` |
| Form requests | Input validation and authorization-adjacent checks | `app/Http/Requests` |
| Controllers | Thin: load props, call services, redirect | `app/Http/Controllers` |
| Services | Business transactions and integrations | `app/Services` |
| Models | Persistence and relationships | `app/Models` |
| Support | Pure helpers (e.g. `Money`) | `app/Support` |

## Key decisions

See the [decision records](adr/README.md). In short:

1. **Inertia + React** instead of a separate SPA: one deploy, session auth, no CORS ([ADR-0001](adr/0001-inertia-react.md)).
2. **Reports in a Spring Boot service**: report logic has one owner and scales independently ([ADR-0002](adr/0002-spring-boot-reports.md)).
3. **Database-agnostic schema**: PostgreSQL by default, MySQL supported, both tested in CI ([ADR-0003](adr/0003-database-agnostic.md)).
4. **Money as integer cents** in application code ([ADR-0004](adr/0004-money-in-cents.md)).
