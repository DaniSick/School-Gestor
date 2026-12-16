# LedgerFlow

[![CI](https://github.com/DaniSick/ledgerflow/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/DaniSick/ledgerflow/actions/workflows/ci.yml)
[![CodeQL](https://github.com/DaniSick/ledgerflow/actions/workflows/codeql.yml/badge.svg?branch=main)](https://github.com/DaniSick/ledgerflow/actions/workflows/codeql.yml)

Multi-company **double-entry accounting system**: chart of accounts, balanced journal entries, trial
balance and general journal (screen + PDF).

**Stack:** Java 25 + Spring Boot (accounting core) · Laravel 13 (web layer) · React 19 + TypeScript (Inertia.js) ·
Tailwind CSS 4 · PostgreSQL / MySQL · Docker (Compose / Swarm) · GitHub Actions.

## Architecture in one line

Browser (React) → Laravel (sign-in, pages) → Java core (accounting rules, balances, reports) → PostgreSQL or MySQL.

## Highlights

* **Java accounting core, hexagonal** — double entry, balances rolled up the account tree and reports, in a
  domain free of framework code. ArchUnit enforces the boundaries.
* **Two backends, one contract** — Java and Laravel are both tested against the same OpenAPI file.
* **Laravel through ports and adapters** — controllers do not know there is an HTTP service behind, and the
  app explains itself when that service is down.
* **React with atomic design** — atoms → molecules → organisms → templates → pages, strict TypeScript.
* **Tested on real databases** — JUnit with Testcontainers on PostgreSQL and MySQL, PHPUnit, and Playwright
  driving a browser against the packaged stack.
* **Quality gates** — coverage minimums, CodeQL, dependency and image scans, protected branches.

## Quick start

Run the whole packaged stack (web app, queue, scheduler, Java core, PostgreSQL, Redis):

```bash
cp .env.example .env
# set APP_KEY (base64:…), DB_PASSWORD and LEDGER_CORE_TOKEN
docker compose up -d --build --wait
docker compose exec app php artisan db:seed   # demo only: creates a super admin with a public password
```

Open http://localhost:8080 (`admin@example.com` / `password`, demo seed only).
MySQL instead of PostgreSQL: `docker compose -f compose.yaml -f compose.mysql.yaml up -d`.
Docker Swarm, secrets and development with Sail: see [Deployment](docs/Deployment.md) and [Development](docs/Development.md).

## Documentation

Full technical documentation lives in [`docs/`](docs/Home.md) and is published to the
[project wiki](https://github.com/DaniSick/ledgerflow/wiki):
[Architecture](docs/Architecture.md) · [Domain model](docs/Domain-Model.md) ·
[Ledger core](docs/Ledger-Core.md) · [Web layer](docs/Backend.md) · [Frontend](docs/Frontend.md) ·
[Development](docs/Development.md) · [Deployment](docs/Deployment.md) ·
[CI/CD](docs/CI-CD.md) · [Security](docs/Security.md) · [ADRs](docs/adr/README.md)

## License

MIT
