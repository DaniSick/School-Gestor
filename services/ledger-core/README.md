# ledgerflow reports service

Read-only Spring Boot service that computes the **Balanza de Comprobación** and the **Libro Diario**
straight from the database Laravel uses, as JSON or PDF. Laravel calls it inside the Docker network
at `http://reports:8080`.

Stack: Spring Boot 4.2, Java 25, Spring JDBC (`JdbcClient`), OpenPDF 4. Supports PostgreSQL and MySQL 8
with the same portable SQL. The connection pool is opened read-only.

## Endpoints

All `/api/**` calls require the header `X-Service-Token: $REPORTS_SERVICE_TOKEN` (401 otherwise).

| Method | Path | Notes |
|---|---|---|
| GET | `/api/v1/empresas/{id}/balanza?desde=YYYY-MM-DD&hasta=YYYY-MM-DD&incluirSinMovimientos=false` | JSON |
| GET | `/api/v1/empresas/{id}/balanza.pdf?...same params` | `balanza_{id}_{desde}_{hasta}.pdf` |
| GET | `/api/v1/empresas/{id}/diario?desde=...&hasta=...` | JSON |
| GET | `/api/v1/empresas/{id}/diario.pdf?...same params` | `libro_diario_{id}_{desde}_{hasta}.pdf` |
| GET | `/actuator/health` | public, no details |

Rules:
- Only lines of pólizas with `finalizado = true` count.
- Balanza: `detalle` accounts of the empresa, ordered by `numero`. `cargosPeriodo`/`abonosPeriodo` cover
  `desde..hasta` (inclusive); `saldo` = cargos − abonos of everything up to `hasta`. With
  `incluirSinMovimientos=false`, accounts with no movement in the period are omitted.
- Diario: pólizas in range ordered by `fecha, id`, lines by `id`; `totales` = sum of the listed lines.
- Amounts are strings with 2 decimals (`"1234.50"`).
- Errors: `{"error": "...", "message": "..."}` — 400 (`invalid_range`, `invalid_parameter`: missing/invalid date,
  `desde > hasta`, more than 366 days), 401 (`unauthorized`), 404 (`empresa_not_found`). Errors are JSON
  even on the `.pdf` routes.

## Environment

| Variable | Required | Description |
|---|---|---|
| `REPORTS_SERVICE_TOKEN` | yes | Shared secret. The service refuses to start if empty. |
| `DB_CONNECTION` | yes | `pgsql` or `mysql` (same values as Laravel) |
| `DB_HOST`, `DB_DATABASE` | yes | |
| `DB_PORT` | no | defaults to 5432 / 3306 |
| `DB_USERNAME`, `DB_PASSWORD` | yes | a read-only DB user is recommended |
| `REPORTS_TIMEZONE` | no | zone for the "Generado" timestamp in PDFs (default `America/Mexico_City`) |
| `REPORTS_DB_POOL_SIZE` | no | max pool size (default 5) |

## Build and test

No local JDK needed:

```bash
cd services/reports
docker run --rm -v "$PWD":/app -v ledgerflow-reports-m2:/root/.m2 -w /app \
  maven:3-eclipse-temurin-25 ./mvnw -B verify

docker build -t ledgerflow-reports .
```

Tests run against H2 in PostgreSQL mode with a copy of the Laravel tables
(`src/test/resources/schema.sql`, fixture in `data.sql`).
