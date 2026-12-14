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

> A fully packaged Docker Compose / Swarm setup is being introduced; this page will be updated with it.

## Database

| Target | Settings |
|---|---|
| PostgreSQL (default) | `DB_CONNECTION=pgsql`, `DB_HOST=pgsql`, `DB_PORT=5432` |
| MySQL container | `COMPOSE_PROFILES=mysql`, `DB_CONNECTION=mysql`, `DB_HOST=mysql`, `DB_PORT=3306` |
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

The feature tests cover authentication (rate limiting, session fixation, role escalation), company
isolation, account rules, double-entry validation, balance roll-up/reversal and the reports client.
