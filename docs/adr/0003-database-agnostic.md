# ADR-0003: Database-agnostic schema

**Status:** Accepted · 2026-12

## Decision
PostgreSQL 18 is the default container. MySQL 8 is available through a Compose profile. Migrations and
queries use only Laravel's schema/query builder; the Java core uses portable SQL and Flyway.
CI runs the full test suite against both engines.

## Consequences
Engine-specific features (e.g. Postgres `ILIKE`, JSONB operators) are avoided unless abstracted.
