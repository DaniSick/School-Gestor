# Changelog

All notable changes. Format based on [Keep a Changelog](https://keepachangelog.com/).

## [Unreleased]

## [0.4.0] - 2026-12-16

### Security
- **Companies are private.** Until now any registered user could read, edit and delete every company. Each user now sees
  only the companies they own or were given access to, with a role per company: Propietario, Contador or Consulta.
  **Existing companies have no owner and users with `id_rol = 1` (such as the demo `admin@example.com`) become super
  admins:** follow the upgrade steps in `docs/Deployment.md`.

### Added
- Super admin with user management: create, edit, deactivate, set a password. `php artisan users:super-admin <email>`.
- "Accesos" section where owners give, change and remove access to their company.
- `ids` filter on the company listings and counters of `ledger-core`.
- Design system on shadcn/ui and Radix: accessible selects, searchable account and company pickers, confirmation
  dialogs and toasts.
- Three visual themes (Lúcido, Moderno and Oscuro) with a switcher in the top bar and on the sign-in pages.
- Redesigned sign-in and sign-up with an animated illustration, shared form components and a button to show passwords.

### Fixed
- Symfony 8.2.2 and a FrankenPHP rebuild for security advisories published on 2026-12-16.
- The chart of accounts shows balances on small screens.

## [0.3.0] - 2026-12-15

### Changed
- **Java owns accounting.** The reports service became `ledger-core` and took over companies, accounts, journal
  types, entries, balances and the accounting tables (Flyway). Laravel is now the web layer and calls it through ports.
- `REPORTS_SERVICE_*` variables are now `LEDGER_CORE_*`. See the upgrade steps in `docs/Deployment.md`.
- Node 26, PHPUnit 13, PHP 8.4 minimum, Maven 3.10.

### Removed
- Accounting models, services, validation and migrations from Laravel, and the `polizas:add-predefined` command.

### Added
- OpenAPI contract tested from both Java and Laravel; hexagonal architecture enforced with ArchUnit.
- Integration tests on real PostgreSQL and MySQL. Outage screen for when the accounting core is unavailable.

### Fixed
- A write whose answer is lost no longer suggests trying again, which could post an entry twice.

## [0.2.0] - 2026-12-15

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
