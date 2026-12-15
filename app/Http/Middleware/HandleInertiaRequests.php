<?php

namespace App\Http\Middleware;

use App\Ledger\Contracts\Companies;
use App\Ledger\Exceptions\LedgerException;
use Illuminate\Http\Request;
use Inertia\Middleware;

class HandleInertiaRequests extends Middleware
{
    protected $rootView = 'app';

    public function __construct(private readonly Companies $companies) {}

    public function share(Request $request): array
    {
        $user = $request->user();

        return [
            ...parent::share($request),
            'appName' => config('app.name'),
            'auth' => [
                'user' => $user?->only(['id', 'name', 'ap1', 'email']),
            ],
            'flash' => fn () => [
                'success' => $request->session()->get('success'),
                'error' => $request->session()->get('error'),
            ],
            // Lightweight company list for the company switcher (id + name only). Page props override
            // shared props with the same key, so this must not be named like any page prop ("empresas").
            'empresasDisponibles' => fn () => $user ? $this->companyOptions() : [],
        ];
    }

    /** The shell must render even when the accounting core is down; the page itself reports the outage. */
    private function companyOptions(): array
    {
        try {
            return $this->companies->options();
        } catch (LedgerException) {
            return [];
        }
    }
}
