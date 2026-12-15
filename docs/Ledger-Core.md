# Ledger core (Spring Boot)

The Java service that owns accounting: companies, chart of accounts, journal types, journal entries,
balances and reports, plus the tables behind them. Source: [`services/ledger-core`](../services/ledger-core) ·
API: [`contracts/ledger-core.openapi.yaml`](../contracts/ledger-core.openapi.yaml) ·
endpoints and settings: [service README](../services/ledger-core/README.md).

Why Java owns this and not Laravel: [ADR-0005](adr/0005-java-accounting-core.md).

## Hexagonal architecture

```mermaid
flowchart LR
    subgraph in [Inbound adapters]
      web[adapter/in/web<br/>REST controllers]
    end
    subgraph hexagon [Application]
      pin[[port/in]] --> svc[application<br/>use cases, transactions] --> dom[domain<br/>rules, plain Java]
      svc --> pout[[port/out]]
    end
    subgraph out [Outbound adapters]
      db[adapter/out/persistence<br/>JDBC]
      pdf[adapter/out/pdf<br/>OpenPDF]
    end
    web --> pin
    db -. implements .-> pout
    pdf -. implements .-> pout
```

Each feature (`empresa`, `cuenta`, `tipopoliza`, `poliza`, `balance`, `report`) has its own `domain`,
`application` and `adapter` packages. The domain imports nothing but the JDK. Features reach each other
only through application ports or `shared`. ArchUnit tests fail the build when any of this is broken.

## Guarantees

* An entry, its lines and every balance it touches are committed together or not at all.
* Writes to one company are serialized with a row lock, so posting and recalculating cannot overwrite each other.
* Amounts are integer cents in memory, `decimal(15,2)` in the database and strings (`"1234.50"`) in JSON.
* Reports run a fixed number of queries over one consistent snapshot, whatever the data size.
* Every `/api` request needs `X-Service-Token`. Only `/actuator/health` is public.

## Database ownership

Flyway creates and evolves the accounting tables; its history is in `ledger_schema_history`. Laravel keeps
its own tables (users, sessions, roles, jobs) and its own migrations in the same database.

The first migration creates only what is missing, so it takes over databases originally created by Laravel
without changing their data. That was tested on both engines with schemas dumped from the real Laravel migrations.

## Tests

| Suite | What it covers |
|---|---|
| Unit and use case | Domain rules, use cases with in-memory ports, architecture rules |
| Integration | The whole API on real PostgreSQL 18 **and** MySQL 8.4 (Testcontainers), including taking over a Laravel database |
| Contract | The running API matches the committed OpenAPI file exactly |

The build fails below 80% line coverage. How to run them: [Development](Development.md).
