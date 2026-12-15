# ADR-0004: Money as integer cents

**Status:** Accepted · 2026-12

## Context
Balances were summed and compared with floats (`$a == $b`), which can misjudge whether an entry
balances. The BCMath extension is not guaranteed in every environment.

## Decision
The database stores `decimal(15,2)`. Application code converts to integer cents
(`Money` in the Java core, `toCents`/`fromCents` in TypeScript) for arithmetic and comparisons.

## Consequences
Exact comparisons up to ~90 trillion, no extension dependency, same rule on client and server.
