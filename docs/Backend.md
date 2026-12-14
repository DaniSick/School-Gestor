# Backend (Laravel)

## Structure

```
app/
├── Http/
│   ├── Controllers/        Thin controllers, one per resource (+ Auth/)
│   ├── Middleware/         HandleInertiaRequests (shared props)
│   └── Requests/           Form requests: all input validation lives here
├── Models/                 Eloquent models (domain vocabulary in Spanish)
├── Console/Commands/       ledger:recalculate-balances, polizas:add-predefined
├── Services/
│   ├── AccountBalances.php Single owner of rolled-up balances (apply / recalculate)
│   ├── PolizaService.php   Posting/editing entries, transactional
│   └── Reports/            HTTP client for the Spring Boot reports service
└── Support/Money.php       Integer-cents money helpers
```

## Routing and company scoping

All accounting resources are nested under a company and declared with `scopeBindings()`:

```php
Route::prefix('empresas/{empresa}')->name('empresas.')->scopeBindings()->group(function () {
    Route::resource('cuentas', CuentaController::class)->except('show');
    Route::resource('polizas', PolizaController::class);
    // ...
});
```

Route parameters are constrained to digits (`Route::pattern`), and DB-backed validation rules start
with `bail`, so malformed ids produce a 404 or a validation error instead of a database exception on
PostgreSQL.

Laravel resolves `{cuenta}` through `$empresa->cuentas()`, so a URL mixing companies is a 404 before
any controller code runs. Relationship names on `Empresa` match the route parameters
(`cuentas`, `tipoPolizas`, `polizas`) for this reason.

## Shared Inertia props

`HandleInertiaRequests::share()` exposes `appName`, `auth.user` (id, name, email only), `flash`
(`success`/`error`) and the company list for the switcher (id and name only).

## Reports

`App\Services\Reports\ReportsClient` calls the reports service with `X-Service-Token`, a 3 s connect
timeout and at most two attempts (only network errors and 5xx are retried). Non-JSON responses are
treated as an outage. Any connection or HTTP error becomes a `ReportsUnavailableException`, which
controllers turn into a friendly flash message. Configuration: `config/services.php` → `reports`.

## Conventions

* Validation only in form requests; controllers receive `$request->validated()`.
* Multi-step writes go through a service inside `DB::transaction`.
* Money is never compared as float: use `App\Support\Money`.
* No query inside loops over user data; the account tree is loaded with one query per request.
