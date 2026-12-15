# ledger-core

Accounting core of LedgerFlow. It owns the accounting domain (companies, chart of accounts, journal types, journal
entries, balances and reports) and its database tables. Laravel keeps users, sessions, cache, jobs and roles, and calls
this service over HTTP inside the Docker network (port 8080).

Stack: Spring Boot 4.2, Java 25, Spring JDBC (`JdbcClient`), Flyway, springdoc-openapi, OpenPDF. PostgreSQL 18 and
MySQL 8.4 run the same SQL.

## Endpoints

The contract is [`contracts/ledger-core.openapi.yaml`](../../contracts/ledger-core.openapi.yaml) (OpenAPI 3.1). Every
`/api/**` call requires `X-Service-Token: $LEDGER_CORE_TOKEN`. The optional `X-User-Id` (numeric) only labels log lines,
including the `ledger.audit` lines that record each committed write.

Paths are relative to `/api/v1`; `{e}` is a company id.

| Methods | Path | Notes |
|---|---|---|
| GET, POST | `/empresas` | list is paged; POST seeds the default chart and journal types |
| GET | `/empresas/options` | id and nombre of every company |
| GET, PUT, DELETE | `/empresas/{e}` | DELETE removes everything the company owns |
| GET, POST | `/empresas/{e}/cuentas` | flat list ordered by `numero` |
| GET | `/empresas/{e}/cuentas/options?tipo=detalle\|acumulativa&exclude={id}` | both filters optional |
| GET, PUT, DELETE | `/empresas/{e}/cuentas/{id}` | 409 when movements or sub-accounts forbid the change |
| GET, POST | `/empresas/{e}/tipos-polizas` | |
| GET, PUT, DELETE | `/empresas/{e}/tipos-polizas/{id}` | 409 on DELETE while in use |
| GET, POST | `/empresas/{e}/polizas` | paged, newest `fecha` first |
| GET, PUT | `/empresas/{e}/polizas/{id}` | there is no DELETE: entries are corrected by editing |
| POST | `/empresas/{e}/balances/recalculate` | 204; rebuilds balances from finalized entries |
| GET | `/empresas/{e}/balanza`, `/balanza.pdf` | `desde`, `hasta`, `incluirSinMovimientos` |
| GET | `/empresas/{e}/diario`, `/diario.pdf` | `desde`, `hasta` (366 days at most) |
| GET | `/stats` | number of companies, accounts and entries |

Outside `/api/v1`: `/api/openapi` and `/api/openapi.yaml` (specification, token required) and `/actuator/health` (public).

Conventions:

- Amounts are strings with 2 decimals; requests also accept JSON numbers. Dates are `YYYY-MM-DD`.
- Pages: `?page=1&size=20` (size up to 100) return `{"data", "page", "size", "total", "lastPage"}`.
- **Request fields are snake_case** (`parent_id`, `tipo_poliza_id`, `lineas[].cuenta_id`), exactly like the Laravel forms;
  **response fields are camelCase**. Validation errors use the request names, so they can be passed to the form as is.
- On PUT, omitting `parent_id` (account), `descripcion` (journal type) or `estatus` (company) keeps the current value.
- Errors are `{"error", "message", "fields"}`, with the message in Spanish:

| Status | `error` | When |
|---|---|---|
| 400 | `validation_failed` | only one with `fields`, keyed by dot path: `{"lineas.0.cargo": ["..."]}` |
| 400 | `invalid_body`, `invalid_parameter`, `invalid_range` | unreadable JSON, malformed path or query value, report period |
| 401 | `unauthorized` | missing or wrong token |
| 404 | `not_found` (`empresa_not_found` in reports) | missing, or owned by another company |
| 405, 406, 415 | `method_not_allowed`, `not_acceptable`, `unsupported_media_type` | |
| 409 | `conflict` | business rule, or a concurrent change |
| 500 | `internal_error` | details are only logged |

## Architecture

Hexagonal, one hexagon per feature. Dependencies point inward:

```
            HTTP                                                          PostgreSQL / MySQL, PDF, log
             |                                                                        ^
             v                                                                        |
  +---------------------+     +----------------------------------------+     +---------------------+
  |  adapter/in/web     |     |  application                           |     |  adapter/out/...    |
  |  controllers, DTOs, | --> |  port/in   <-- implements -- services  |     |  persistence, pdf,  |
  |  request parsing    |     |                 uses |                 |     |  log                |
  +---------------------+     |                      v                 |     |                     |
                              |                  port/out  <-----------|---- |  implements         |
                              +----------------------|-----------------+     +---------------------+
                                                     v
                                        +-------------------------+
                                        |  domain (plain Java)    |
                                        +-------------------------+
```

```
dev.ledgerflow.core
|-- empresa | cuenta | tipopoliza | poliza | balance | report
|   |-- domain                    entities, value objects, business rules
|   |-- application               use cases and transactions
|   |   |-- port/in               what the feature offers
|   |   `-- port/out              what it needs from outside
|   `-- adapter
|       |-- in/web                controllers, request and response bodies
|       `-- out/persistence, pdf  JdbcClient and OpenPDF
|-- shared                        money, hierarchy, errors, paging; form parsing, filters, error handler; audit log
|-- config                        composition root: datasource, filters, PDF renderer, OpenAPI
`-- migration                     Flyway
```

- Features use each other only through application ports: `poliza` and `cuenta` use `balance`, all of them use
  `EmpresaAccess`. `empresa` seeds new companies through its outbound port `NewEmpresaSeeder`, implemented by `cuenta`
  and `tipopoliza`, so it depends on neither.
- A request is read by the web adapter into a `Submission`: the data plus the problems found in it. The use case first
  checks that the target exists (404), adds what only it can detect (duplicates, foreign references, double entry) and
  rejects everything at once.
- Every write locks its company row first, so accounting writes of one company run one after another and their checks and
  balances stay valid until they commit. Reads do not wait.
- `ArchitectureTest` (ArchUnit) enforces these rules, including the absence of package cycles.

## Database

Flyway runs on startup (history table `ledger_schema_history`) and waits for the database to be reachable. The schema is
shared with Laravel, so `baseline-on-migrate` is on with baseline version 0, and `V1` is a Java migration that creates each
table and index only when it is missing:

- database created by the Laravel migrations: nothing changes;
- empty database, or one with only Laravel's own tables: the five accounting tables are created with the names, types,
  keys and indexes Laravel used. The exception is `cuentas.tipo`, a `varchar(20)` with a CHECK instead of an ENUM (MySQL)
  or `varchar(255)` (PostgreSQL).

Laravel must not create these tables as well: if its accounting migrations run after `V1`, they fail because the tables
(or the reporting indexes) already exist. Remove them or guard them with `Schema::hasTable` / `Schema::hasIndex`.

MySQL cannot roll back DDL. If `V1` is interrupted there, delete its failed row from `ledger_schema_history` and restart:
it continues with whatever is missing.

Later changes are normal versioned migrations in `dev.ledgerflow.core.migration`. The database user needs DDL rights.

## Environment

| Variable | Required | Description |
|---|---|---|
| `LEDGER_CORE_TOKEN` | yes | shared secret; the service refuses to start if empty |
| `DB_CONNECTION` | yes | `pgsql` or `mysql`, as in Laravel |
| `DB_HOST`, `DB_DATABASE` | yes | |
| `DB_PORT` | no | 5432 / 3306 by default |
| `DB_USERNAME`, `DB_PASSWORD` | yes | read-write user |
| `LEDGER_CORE_TIMEZONE` | no | zone of the "Generado" timestamp in PDFs (default `America/Mexico_City`) |
| `LEDGER_CORE_DB_POOL_SIZE` | no | maximum pool size (default 10) |

In the image, any of them can be given as `<NAME>_FILE` with the path of a secret.

## Build and test

Only Docker is needed. Run it from the root of the repository, because a test compares the published contract with
`contracts/`:

```bash
docker run --rm --network host --memory 1500m \
  -v "$PWD":/repo -v ledgerflow-reports-m2:/root/.m2 -v /var/run/docker.sock:/var/run/docker.sock \
  -e MAVEN_OPTS=-Xmx512m -w /repo/services/ledger-core \
  maven:3-eclipse-temurin-25 ./mvnw -B verify

docker build -t ledgerflow-ledger-core services/ledger-core
```

`verify` runs the unit, use-case (in-memory fakes) and architecture tests, then the integration suite (`*IT`,
Testcontainers) on PostgreSQL 18 and after that on MySQL 8.4, with one database container alive at a time. It fails below
80% line coverage; the report is in `target/site/jacoco`.

While iterating:

```bash
./mvnw test                                                              # no database
./mvnw verify -Dskip.it.mysql=true -Dit.test=PolizaApiIT -Dsurefire.failIfNoSpecifiedTests=false -Djacoco.haltOnFailure=false
./mvnw verify -Dskip.it.mysql=true -Dit.test=OpenApiContractIT -Djacoco.haltOnFailure=false -Dcontract.update=true   # regenerate the contract
```

`src/test/resources/laravel/*.sql` are dumps of databases created with `php artisan migrate`, used to check the migration.
