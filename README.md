# LedgerFlow

[![CI](https://github.com/DaniSick/ledgerflow/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/DaniSick/ledgerflow/actions/workflows/ci.yml)
[![CodeQL](https://github.com/DaniSick/ledgerflow/actions/workflows/codeql.yml/badge.svg?branch=main)](https://github.com/DaniSick/ledgerflow/actions/workflows/codeql.yml)

Multi-company **double-entry accounting system**: chart of accounts, balanced journal entries, trial
balance and general journal (screen + PDF).

**Stack:** Laravel 13 · React 19 + TypeScript (Inertia.js) · Tailwind CSS 4 · Spring Boot reports
service · PostgreSQL / MySQL · Docker (Compose / Swarm) · GitHub Actions.

## Highlights

* **Correct accounting core** — double-entry validation, balances rolled up the account hierarchy,
  transactional posting with reversal on edit, integer-cents money.
* **Tenant isolation** — every company-scoped URL is resolved through the company (`scopeBindings`).
* **Database-agnostic** — PostgreSQL by default, MySQL supported; CI tests both.
* **Clean frontend** — atomic design (atoms → molecules → organisms → templates → pages), strict TypeScript.
* **Quality gates** — Pint, PHPUnit feature tests, TypeScript, CodeQL, dependency review, audits,
  protected branches.

## Quick start

Run the whole packaged stack (web app, queue, scheduler, reports service, PostgreSQL, Redis):

```bash
cp .env.example .env
# set APP_KEY (base64:…), DB_PASSWORD and REPORTS_SERVICE_TOKEN
docker compose up -d --build
docker compose exec app php artisan db:seed
```

Open http://localhost:8080 (`admin@example.com` / `password`, demo seed only).
MySQL instead of PostgreSQL: `docker compose -f compose.yaml -f compose.mysql.yaml up -d`.
Docker Swarm, secrets and development with Sail: see [Deployment](docs/Deployment.md) and [Development](docs/Development.md).

## Documentation

Full technical documentation lives in [`docs/`](docs/Home.md) and is published to the
[project wiki](https://github.com/DaniSick/ledgerflow/wiki):
[Architecture](docs/Architecture.md) · [Domain model](docs/Domain-Model.md) ·
[Backend](docs/Backend.md) · [Frontend](docs/Frontend.md) · [Reports service](docs/Reports-Service.md) ·
[Development](docs/Development.md) · [Deployment](docs/Deployment.md) ·
[CI/CD](docs/CI-CD.md) · [Security](docs/Security.md) · [ADRs](docs/adr/README.md)

## License

MIT
