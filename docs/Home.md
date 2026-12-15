# LedgerFlow documentation

LedgerFlow is a multi-company **double-entry accounting system**: each company keeps its own chart of
accounts, posts balanced journal entries (*pólizas*), and produces a trial balance (*balanza de
comprobación*) and a general journal (*libro diario*) as screens or PDFs.

> The `docs/` folder is the source of truth. The GitHub Wiki is generated from it — edit here, not in the wiki.

| Page | What it covers |
|---|---|
| [Architecture](Architecture.md) | Components, request flow, layering, key decisions |
| [Domain model](Domain-Model.md) | Accounting concepts, entities, business rules |
| [Backend](Backend.md) | Laravel structure, routing, validation, services |
| [Frontend](Frontend.md) | React + Inertia, atomic design, conventions |
| [Reports service](Reports-Service.md) | Spring Boot microservice: design, API, tests |
| [Development](Development.md) | Local setup, commands, tests |
| [Deployment](Deployment.md) | Docker images, Compose and Swarm |
| [CI/CD and Git workflow](CI-CD.md) | Pipelines, branch rules, release flow |
| [Security](Security.md) | Controls in place and known gaps |
| [Decision records](adr/README.md) | Why things are the way they are |

## Tech stack

| Layer | Technology |
|---|---|
| Web app | Laravel 13 · PHP 8.4 |
| UI | React 19 · TypeScript · Inertia.js 3 · Tailwind CSS 4 · Vite 8 |
| Reports | Spring Boot 4.2 · Java 25 · JDBC · OpenPDF |
| Database | PostgreSQL 18 (default) or MySQL 8 |
| Runtime | Docker · FrankenPHP · Compose / Swarm · GHCR |
| Tooling | pnpm · Pint · Rector · PHPUnit · GitHub Actions · CodeQL · Dependabot |
