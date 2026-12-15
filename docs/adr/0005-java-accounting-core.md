# ADR-0005: Java owns the accounting domain

**Status:** Accepted · 2026-12 · extends [ADR-0002](0002-spring-boot-reports.md)

## Context
Accounting was split: Laravel wrote entries and balances while a Java service computed reports from the
same tables. Rules about the same data lived in two languages. The project also aims to make Java the main
backend while keeping PHP.

## Decision
The reports service became `ledger-core` and owns every accounting rule and table. Laravel is the web layer:
sign-in, users, sessions and Inertia pages. Both sides follow ports and adapters:

* Java: domain and use cases independent of Spring MVC, JDBC and OpenPDF, checked with ArchUnit.
* PHP: controllers depend on the interfaces in `App\Ledger\Contracts`; only `App\Ledger\Http` knows about HTTP.

The OpenAPI file in `contracts/` is tested from both sides: Java proves it serves it, and Laravel's tests
validate each request sent and each response faked against it.

## Consequences
* Each rule exists once. Laravel forwards forms and shows the errors Java returns, under the same field names.
* Accounting pages need the Java service. Without it users can still sign in and see an explanation.
* A page costs a few internal HTTP calls instead of SQL queries.
* Writes are never retried automatically, because repeating one could post an entry twice.
* `php artisan migrate:fresh` also drops the accounting tables: restart `ledger-core` afterwards to recreate them.
* For an application of this size a single backend would be simpler. The split is a deliberate choice to
  demonstrate integrating two.
