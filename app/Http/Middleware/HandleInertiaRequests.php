<?php

namespace App\Http\Middleware;

use App\Access\CompanyAccess;
use App\Access\CompanyRole;
use App\Ledger\Contracts\Companies;
use App\Ledger\Exceptions\LedgerException;
use App\Models\User;
use Illuminate\Http\Request;
use Inertia\Middleware;

class HandleInertiaRequests extends Middleware
{
    protected $rootView = 'app';

    public function __construct(private readonly Companies $companies, private readonly CompanyAccess $access) {}

    public function share(Request $request): array
    {
        $user = $request->user();

        return [
            ...parent::share($request),
            'appName' => config('app.name'),
            'auth' => [
                'user' => $user ? [...$user->only(['id', 'name', 'ap1', 'email']), 'superAdmin' => $user->isSuperAdmin()] : null,
            ],
            'flash' => fn () => [
                'success' => $request->session()->get('success'),
                'error' => $request->session()->get('error'),
            ],
            // Lightweight company list for the company switcher (id, name and the role of the user). Page props override
            // shared props with the same key, so this must not be named like any page prop ("empresas").
            'empresasDisponibles' => fn () => $user ? $this->companyOptions($user) : [],
        ];
    }

    /** The shell must render even when the accounting core is down; the page itself reports the outage. */
    private function companyOptions(User $user): array
    {
        try {
            $roles = $this->access->roles($user);

            return array_map(fn (array $company) => [
                ...$company,
                'rol' => $user->isSuperAdmin() ? CompanyRole::Propietario->value : $roles[$company['id']]->value,
            ], $this->companies->options($user->isSuperAdmin() ? null : array_keys($roles)));
        } catch (LedgerException) {
            return [];
        }
    }
}
