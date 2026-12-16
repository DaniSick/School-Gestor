# Deployment (Docker Compose and Swarm)

LedgerFlow ships as two images built from this repository:

| Image | Source | Runs |
|---|---|---|
| `ghcr.io/danisick/ledgerflow-app` | `docker/app/Dockerfile` | FrankenPHP (Caddy + PHP 8.4) web server, queue worker, scheduler |
| `ghcr.io/danisick/ledgerflow-ledger-core` | `services/ledger-core/Dockerfile` | Java accounting core |

The app image is a multi-stage build: Composer dependencies → pnpm/Vite assets → slim runtime that runs
as `www-data`, with OPcache and production caches. The same image is reused for `queue` and
`scheduler` with a different command.

## Topology

```mermaid
flowchart LR
    subgraph frontend
      app[app :8080]
    end
    subgraph backend
      app --- redis[(redis)]
      app --- pgsql[(pgsql)]
      queue --- redis
      scheduler --- redis
      app -- token --> core[ledger-core :8080]
      core --- pgsql
    end
```

Only `app` publishes a port (8080). Both images run as non-root users (`www-data`, uid 10001). `ledger-core`, the database and Redis are reachable only on the internal
`backend` network.

## Docker Compose (single host)

```bash
cp .env.example .env
# Set at least: APP_KEY (php artisan key:generate --show), DB_PASSWORD, LEDGER_CORE_TOKEN
docker compose up -d --build --wait
docker compose exec app php artisan db:seed     # optional demo data; never on a public server (known super admin password)
```

Open http://localhost:8080. Migrations run automatically on start (`RUN_MIGRATIONS=true`, guarded by
`migrate --isolated` so replicas don't race).

### Choosing the database

| Goal | Command / settings |
|---|---|
| PostgreSQL container (default) | `docker compose up -d` |
| MySQL container | `docker compose -f compose.yaml -f compose.mysql.yaml up -d` |
| Any existing server or container | set `DB_CONNECTION`, `DB_HOST`, `DB_PORT`, credentials in `.env` |

## Docker Swarm

`compose.yaml` is Swarm-compatible (`deploy:` sections, list-style `depends_on`, no profiles). Swarm
does not build, so publish images first (CI does it on every push to `main`/`demo`), then:

```bash
docker swarm init                                   # once
printf '%s' "base64:..."  | docker secret create app_key -
printf '%s' "db-password" | docker secret create db_password -
printf '%s' "long-token"  | docker secret create ledger_core_token -

export TAG=main DB_PASSWORD=unused   # real value comes from the db_password secret
docker stack deploy -c compose.yaml -c compose.secrets.yaml ledgerflow
docker service scale ledgerflow_app=3
```

The entrypoint turns every `VAR_FILE=/run/secrets/x` into `VAR`, so the same image works with plain
environment variables (Compose) and Docker secrets (Swarm). Updates roll with `start-first` and
automatic rollback on failure.

## Environment reference

| Variable | Default | Notes |
|---|---|---|
| `APP_KEY` / `APP_KEY_FILE` | — | Required |
| `APP_URL` | `http://localhost:8080` | |
| `APP_PORT` | `8080` | Published port of `app` |
| `DB_CONNECTION` | `pgsql` | `pgsql` or `mysql` |
| `DB_HOST` / `DB_PORT` | `pgsql` / `5432` | |
| `DB_DATABASE` / `DB_USERNAME` | `ledgerflow` | |
| `DB_PASSWORD` / `DB_PASSWORD_FILE` | — | Required |
| `LEDGER_CORE_TOKEN` / `_FILE` | — | Required; shared by app and ledger-core |
| `RUN_MIGRATIONS` | `true` (app) | |
| `APP_REPLICAS`, `LEDGER_CORE_REPLICAS` | `1` | Swarm scaling |
| `REGISTRY`, `TAG` | `ghcr.io/danisick`, `latest` | Image coordinates |

## Upgrading from a version with the `reports` service

1. **Back up the database.**
2. In `.env`, rename `REPORTS_SERVICE_TOKEN` to `LEDGER_CORE_TOKEN`. If it is missing, `ledger-core` refuses to start and
   restarts in a loop (`docker compose logs ledger-core` says why). In Swarm, create the `ledger_core_token` secret.
   Outside the packaged stack (Sail, custom setups) also set `LEDGER_CORE_URL=http://ledger-core:8080`.
3. Remove `REPORTS_DB_USERNAME`, `REPORTS_DB_PASSWORD` and `REPORTS_REPLICAS`: they are ignored. The Java service now
   uses `DB_USERNAME`, which needs write and DDL permissions because the service owns the accounting tables.
   For replicas use `LEDGER_CORE_REPLICAS`.
4. Start the new version and drop the old container: `docker compose up -d --remove-orphans`, or
   `docker stack deploy --prune …` in Swarm. `ledger-core` adopts the existing tables without changing data.

Going back to the previous version works for databases it created. One first created by this version cannot be used by
the old one, whose migrations would try to create the accounting tables again.

## Upgrading to roles and private companies

Companies that already exist have no owner, so **after upgrading only super admins see them**.

1. **Back up the database**, then update `ledger-core` before `app`. In the other order nobody sees other people's companies, but
   counts and pagination include them until `ledger-core` is updated.
2. Check who is a super admin: every user with `id_rol = 1`. To add one:
   `docker compose exec app php artisan users:super-admin email@example.com`.
   If you loaded the demo data, change the password of `admin@example.com` or deactivate it.
3. Sign in as super admin, open each company and give its people access in **Accesos**.

## Verified

| Scenario | Result |
|---|---|
| `docker compose up -d --build` (PostgreSQL) | migrations on boot, login, post entry, balanza JSON + diario PDF through Laravel → ledger-core |
| `-f compose.yaml -f compose.mysql.yaml` | same flow on MySQL 8.4 |
| `docker stack config` with each overlay | valid Swarm stack |
| CI (`docker.yml`) | builds both images, Trivy scan (fixable HIGH/CRITICAL fail the build), Compose smoke and browser tests on PostgreSQL and MySQL, pushes to GHCR on `demo`/`main` |

Image tags published by CI: `demo`, `main`, `latest` (main), `sha-<commit>`.
