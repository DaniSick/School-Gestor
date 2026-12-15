<?php

namespace App\Providers;

use App\Ledger\Contracts\Accounts;
use App\Ledger\Contracts\Companies;
use App\Ledger\Contracts\EntryTypes;
use App\Ledger\Contracts\JournalEntries;
use App\Ledger\Contracts\Reports;
use App\Ledger\Http\HttpAccounts;
use App\Ledger\Http\HttpCompanies;
use App\Ledger\Http\HttpEntryTypes;
use App\Ledger\Http\HttpJournalEntries;
use App\Ledger\Http\HttpReports;
use Illuminate\Support\Facades\URL;
use Illuminate\Support\ServiceProvider;

class AppServiceProvider extends ServiceProvider
{
    /** Accounting ports and the adapters that reach the Java core over HTTP. */
    public array $bindings = [
        Accounts::class => HttpAccounts::class,
        Companies::class => HttpCompanies::class,
        EntryTypes::class => HttpEntryTypes::class,
        JournalEntries::class => HttpJournalEntries::class,
        Reports::class => HttpReports::class,
    ];

    /**
     * Bootstrap any application services.
     */
    public function boot(): void
    {
        // Generate https URLs only when the public URL is https (e.g. behind a TLS-terminating proxy).
        // Forcing it unconditionally broke plain-HTTP deployments such as `docker compose up` on localhost.
        if (str_starts_with((string) config('app.url'), 'https://')) {
            URL::forceScheme('https');
        }
    }
}
