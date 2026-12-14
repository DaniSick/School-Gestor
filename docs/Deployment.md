# Deployment (Docker Compose and Swarm)

LedgerFlow ships as two images built from this repository:

| Image | Source | Runs |
|---|---|---|
| `ghcr.io/danisick/ledgerflow-app` | `docker/app/Dockerfile` | FrankenPHP (Caddy + PHP 8.4) web server, queue worker, scheduler |
| `ghcr.io/danisick/ledgerflow-reports` | `services/reports/Dockerfile` | Spring Boot reports service |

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
      app -- token --> reports[reports :8080]
      reports --- pgsql
    end
```

Only `app` publishes a port (8080). Both images run as non-root users (`www-data`, uid 10001). `reports`, the database and Redis are reachable only on the internal
`backend` network.

## Docker Compose (single host)

```bash
cp .env.example .env
# Set at least: APP_KEY (php artisan key:generate --show), DB_PASSWORD, REPORTS_SERVICE_TOKEN
docker compose up -d --build
docker compose exec app php artisan db:seed     # optional demo data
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
printf '%s' "long-token"  | docker secret create reports_token -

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
| `REPORTS_SERVICE_TOKEN` / `_FILE` | — | Required; shared by app and reports |
| `REPORTS_DB_USERNAME` / `REPORTS_DB_PASSWORD` | DB user | Use a read-only user in production |
| `RUN_MIGRATIONS` | `true` (app) | |
| `APP_REPLICAS`, `REPORTS_REPLICAS` | `1` | Swarm scaling |
| `REGISTRY`, `TAG` | `ghcr.io/danisick`, `latest` | Image coordinates |

## Verified

| Scenario | Result |
|---|---|
| `docker compose up -d --build` (PostgreSQL) | migrations on boot, login, post entry, balanza JSON + diario PDF through Laravel → reports |
| `-f compose.yaml -f compose.mysql.yaml` | same flow on MySQL 8.4 |
| `docker stack config` with each overlay | valid Swarm stack |
| CI (`docker.yml`) | builds both images, Trivy scan (fixable HIGH/CRITICAL fail the build), Compose smoke test on PostgreSQL and MySQL, pushes to GHCR on `demo`/`main` |

Image tags published by CI: `demo`, `main`, `latest` (main), `sha-<commit>`.
