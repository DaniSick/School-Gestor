# LedgerFlow documentation

LedgerFlow is a multi-company **double-entry accounting system**: each company keeps its own chart of
accounts, posts balanced journal entries (*pólizas*), and produces a trial balance (*balanza de
comprobación*) and a general journal (*libro diario*) as screens or PDFs.

> The `docs/` folder is the source of truth. The GitHub Wiki is generated from it — edit here, not in the wiki.

| Page | What it covers |
|---|---|
| [Architecture](Architecture.md) | Components, request flow, layering, key decisions |
| [Domain model](Domain-Model.md) | Accounting concepts, entities, business rules |
| [Ledger core](Ledger-Core.md) | Java accounting core: hexagonal design, guarantees, tests |
| [Web layer](Backend.md) | Laravel: ports and adapters, failures, tests |
| [Frontend](Frontend.md) | React + Inertia, atomic design, conventions |
| [Development](Development.md) | Local setup, commands, tests |
| [Deployment](Deployment.md) | Docker images, Compose and Swarm |
| [CI/CD and Git workflow](CI-CD.md) | Pipelines, branch rules, release flow |
| [Security](Security.md) | Controls in place and known gaps |
| [Decision records](adr/README.md) | Why things are the way they are |

## Tech stack

| Layer | Technology |
|---|---|
| Web layer | Laravel 13 · PHP 8.4 |
| UI | React 19 · TypeScript · Inertia.js 3 · Tailwind CSS 4 · Vite 8 |
| Accounting core | Java 25 · Spring Boot 4.2 · Flyway · JDBC · OpenPDF |
| Database | PostgreSQL 18 (default) or MySQL 8 |
| Runtime | Docker · FrankenPHP · Compose / Swarm · GHCR |
| Tooling | pnpm · Pint · Rector · PHPUnit · JUnit · Testcontainers · ArchUnit · Playwright · GitHub Actions · CodeQL · Dependabot |
