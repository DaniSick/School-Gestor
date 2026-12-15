# Development

## Requirements

Docker (with Compose), PHP 8.4 + Composer and Node 22 + pnpm (only needed for running tools on the host).

## First run (Laravel Sail)

```bash
cp .env.example .env                 # PostgreSQL by default
composer install
./vendor/bin/sail up -d              # app, pgsql, redis, mailpit…
./vendor/bin/sail artisan key:generate
./vendor/bin/sail artisan migrate --seed
pnpm install && pnpm dev             # or: pnpm build
```

The `reports` container (Spring Boot) is built from `services/reports` the first time; set
`REPORTS_SERVICE_TOKEN` in `.env` to any long random string (`openssl rand -hex 32`).

Open http://localhost and sign in with `admin@example.com` / `password` (seeded, local only).

### Compose files

| File | Purpose | How to use |
|---|---|---|
| `compose.dev.yaml` | Development with Laravel Sail (bind mounts, Vite, Mailpit, Selenium) | `./vendor/bin/sail …` (`SAIL_FILES=compose.dev.yaml` in `.env`) |
| `compose.yaml` | Packaged, production-like stack | `docker compose up -d --build` — see [Deployment](Deployment.md) |
| `compose.mysql.yaml` | Overlay: MySQL instead of PostgreSQL | add `-f compose.mysql.yaml` |
| `compose.secrets.yaml` | Overlay: Docker Swarm secrets | `docker stack deploy -c compose.yaml -c compose.secrets.yaml` |

## Database

| Target | Settings |
|---|---|
| PostgreSQL (default) | `DB_CONNECTION=pgsql`, `DB_HOST=pgsql`, `DB_PORT=5432` |
| MySQL container (Sail) | `COMPOSE_PROFILES=mysql`, `DB_CONNECTION=mysql`, `DB_HOST=mysql`, `DB_PORT=3306` |
| External server/container | `DB_HOST=host.docker.internal` (or its host name) and its port |
| SQLite (no Docker) | `DB_CONNECTION=sqlite`, comment out the other `DB_*` |

Migrations use only Laravel's schema builder, so they run unchanged on every engine.

## Tests and quality

```bash
./vendor/bin/sail test        # PHPUnit feature tests (needs the database container)
./vendor/bin/pint             # code style (CI runs pint --test)
./vendor/bin/rector --dry-run # framework upgrade rules
pnpm typecheck                # TypeScript

# Reports service (no local JDK needed)
cd services/reports && docker run --rm -v "$PWD":/app -v ledgerflow-reports-m2:/root/.m2 -w /app \
  maven:3-eclipse-temurin-25 ./mvnw -B verify
```

### End-to-end tests (Playwright)

`e2e/` drives a real browser through the full stack (React → Laravel → Java → database): sign-in and
registration, company creation, posting entries, rejected entries, deletion guards, reports and PDF
download, plus navigation at desktop and mobile widths. The database must be seeded.

```bash
pnpm exec playwright install chromium                # once
E2E_BASE_URL=http://localhost pnpm e2e               # against Sail
E2E_BASE_URL=http://localhost:8080 pnpm e2e          # against the packaged stack
```

The tests create their own companies and users and do not remove them: do not point them at real data.

The feature tests cover authentication (rate limiting, session fixation, role escalation), company
isolation, account rules, double-entry validation, balance roll-up/reversal and the reports client.
