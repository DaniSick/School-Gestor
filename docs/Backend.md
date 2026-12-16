# Web layer (Laravel)

Laravel handles sign-in, users, sessions and pages. Accounting rules live in the
[Java core](Ledger-Core.md); none are duplicated here.

## Structure

```
app/
├── Access/              Roles, permissions and who may see which company
├── Http/
│   ├── Controllers/     One per resource: ask a port, render a page or redirect
│   ├── Middleware/      HandleInertiaRequests (props shared by every page), EnsureUserIsActive
│   └── Requests/        Sign-in, registration, users and report period
├── Ledger/
│   ├── Contracts/       Ports: Companies, Accounts, EntryTypes, JournalEntries, Reports
│   ├── Http/            Adapters that call ledger-core, over a shared LedgerClient
│   └── Exceptions/      What can go wrong, with messages safe to show
├── Console/Commands/    ledger:recalculate-balances, users:super-admin
└── Models/              User, Acceso, Menu
```

`AppServiceProvider::$bindings` connects each port to its adapter.

## How failures are handled

| Exception | Cause | The user sees |
|---|---|---|
| `LedgerValidationFailed` | Invalid data | The form again, with an error per field |
| `LedgerRejected` | A business rule refused it | A message on the same page |
| `LedgerNotFound` | Missing, or of another company | 404 |
| `LedgerUnavailable` | Core down, failing or misconfigured | Outage screen (503) |
| `LedgerOutcomeUnknown` | A write got no usable answer, so it may have been saved | A message asking to check the list before trying again |

Reads are attempted twice on network errors and 5xx. Writes are sent once, because repeating one whose answer
was lost could post it twice. They wait up to 20 s, longer than the core's 5 s lock timeout, so a busy company gets
a clear refusal rather than silence.

## Conventions

* Controllers forward only the fields they know, under the names the core uses in its errors.
* Every route about a company sits in the `{empresa}` group or names its gate; see [Security](Security.md#roles-and-permissions).
* Route ids are digits only, so malformed URLs are a 404 without calling the core.
* Page props override shared props with the same key: shared props need names no page uses.

## Tests

Feature tests replace the core with `Tests\Support\FakesLedger`. It validates every request and every faked
response against the OpenAPI contract, so a test cannot pass with data the real service would never accept or send.
