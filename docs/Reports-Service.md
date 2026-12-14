# Reports service (Spring Boot)

Source: [`services/reports`](../services/reports) · API contract and environment: [service README](../services/reports/README.md).

## Why a separate service

See [ADR-0002](adr/0002-spring-boot-reports.md). Report calculation is read-only, set-based and
CPU-heavy (PDF rendering), so it lives outside the PHP request cycle and can scale on its own.

## Design

| Layer | Package | Notes |
|---|---|---|
| Web | `web` | `ReportController` (JSON + `.pdf`), `ApiExceptionHandler` → `{"error","message"}` |
| Security | `security` | `ServiceTokenFilter`: SHA-256 + constant-time comparison of `X-Service-Token` |
| Domain | `report` | `ReportService`, `ReportRepository` (`JdbcClient`), records for DTOs, `Money` |
| PDF | `pdf` | OpenPDF renderer, Spanish headings |
| Config | `config` | Builds the read-only pool from Laravel's `DB_*` variables |

* **Fixed query count:** balanza runs 2 queries, diario 3, regardless of data size, inside one
  read-only `REPEATABLE READ` transaction so every query sees the same snapshot.
* **Portable SQL** (PostgreSQL 18 and MySQL 8), money as `BigDecimal` serialized as `"1234.50"`.
* Balances are computed **from journal lines** (finalized entries only), not from the denormalized
  `cuentas.cargo/haber`, so reports are correct even if balances drift.
* Refuses to start without a token; `/actuator/health` is the only public endpoint.

## How Laravel uses it

`App\Services\Reports\ReportsClient` → `GET http://reports:8080/api/v1/empresas/{id}/{balanza|diario}[.pdf]`.
React renders the JSON (`Reportes/Balanza`, `Reportes/Diario`); PDFs are streamed back as downloads.

## Tests

22 tests (`./mvnw verify`, run in CI by the *Reports service (Java)* job) against H2 in PostgreSQL mode
with the Laravel schema: period sums, balance up to `hasta`, exclusion of drafts and other companies,
empty-account filter, ordering, PDFs, 400/401/404 handling and startup validation. The image was also
verified manually against real PostgreSQL 18 and MySQL 8.
