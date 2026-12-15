# Development

## Requirements

Docker (with Compose), PHP 8.4 + Composer and Node 26 + pnpm (only needed for running tools on the host).

## First run (Laravel Sail)

```bash
cp .env.example .env                 # PostgreSQL by default
composer install
./vendor/bin/sail up -d              # app, pgsql, redis, mailpit…
./vendor/bin/sail artisan key:generate
./vendor/bin/sail artisan migrate --seed
pnpm install && pnpm dev             # or: pnpm build
```

The `ledger-core` container (Java) is built from `services/ledger-core` the first time. Set `LEDGER_CORE_TOKEN`
in `.env` to a long random string (`openssl rand -hex 32`) before starting. It creates the accounting tables;
seeding needs it running, because the demo companies are created through it (if it is still starting, seeding stops
before inserting anything: just run it again).

> `artisan migrate:fresh` drops **every** table, including the accounting ones. Restart the service afterwards
> (`./vendor/bin/sail restart ledger-core`) so it creates them again, then seed.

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

Laravel's and the Java core's migrations run on both PostgreSQL and MySQL. SQLite only works for the web layer's own tests.

## Tests and quality

```bash
./vendor/bin/sail test        # PHPUnit feature tests (needs the database container)
./vendor/bin/pint             # code style (CI runs pint --test)
./vendor/bin/rector --dry-run # framework upgrade rules
pnpm typecheck                # TypeScript

# Java core: no local JDK needed, run from the repository root. Needs Docker and about 2 GB of free memory.
docker run --rm --network host --memory 1500m -v "$PWD":/repo -v ledgerflow-m2:/root/.m2 \
  -v /var/run/docker.sock:/var/run/docker.sock -e MAVEN_OPTS=-Xmx512m -w /repo/services/ledger-core \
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

The feature tests cover authentication (rate limiting, session fixation, role escalation), every page and form,
how failures of the Java core are shown, and that all traffic with it respects the OpenAPI contract. The accounting
rules themselves are tested in the Java service.
