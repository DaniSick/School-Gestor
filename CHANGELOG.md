# Changelog

All notable changes. Format based on [Keep a Changelog](https://keepachangelog.com/).

## [Unreleased]

### Added
- Spring Boot 4.2 / Java 25 reports service (`services/reports`): trial balance and general journal as JSON and PDF, 22 tests.
- Reporting indexes migration (PostgreSQL does not index foreign keys automatically).
- CI job for the Java service; CodeQL for Java; Dependabot for Maven.
- Packaged Docker images (FrankenPHP app, Spring Boot reports), `compose.yaml` for Compose and Swarm,
  MySQL and Swarm-secrets overlays, `*_FILE` secrets convention, migrations on boot with `--isolated`.
- `docker.yml` workflow: image build, Trivy scan, Compose smoke tests (PostgreSQL + MySQL), GHCR publishing.

### Changed
- Sail moved to `compose.dev.yaml` (`SAIL_FILES`); `compose.yaml` is the packaged stack.
- https URLs are forced only when `APP_URL` is https (fixes plain-HTTP deployments).

### Fixed
- The companies page (`/empresas`) rendered blank: the shared `empresas` prop collided with the page's own.
- Validation messages are now in Spanish.

### Testing
- Playwright end-to-end suite running in CI against the packaged stack; 80% PHP coverage gate.

## [0.1.0] - 2026-12-14

### Added
- Inertia + React 19 + TypeScript frontend with atomic design (replaces Livewire/Blade).
- Company-scoped nested routes with `scopeBindings()`; company switcher.
- `PolizaService`: transactional posting, balance roll-up to ancestors, reversal on edit.
- Reports delegated to the Spring Boot service through `ReportsClient`.
- Feature test suite (31 tests) running on PostgreSQL and MySQL in CI.
- Technical documentation (`docs/`) and ADRs.
- `AccountBalances` service and `ledger:recalculate-balances` command to rebuild balances from the journal.

### Changed
- Laravel 11 → 13 (Rector), PHPUnit 12, Tailwind 4, Vite 8; npm → pnpm.
- Repository renamed to **LedgerFlow**.

### Fixed
- Editing an entry no longer leaves stale account balances (previous lines are reversed).
- Registration now stores last names, CURP and sex (were silently dropped).
- Account numbers are unique per company instead of globally.
- Accounts, parents and journal types from another company can no longer be referenced.
- Deleting an account/journal type with movements no longer cascades away posted entries.
- Login is rate limited and regenerates the session.
- Re-parenting an account now moves its balance to the new ancestors.
- A summary account with sub-accounts can no longer become a detail account.
- Non-numeric ids no longer cause database errors on PostgreSQL.
- Reports client no longer retries client errors and handles non-JSON responses.
- Default journal-entry date uses the server timezone instead of the browser's UTC date.

### Removed
- Journal-entry deletion endpoint (posted entries are corrected by editing).
- Livewire, DomPDF, Alpine CDN, phosphor-icons (runtime CSS from unpkg), dev-only routes and commands.

### Security
- Resolved 35 Laravel 11 security advisories by upgrading to 13.x.
