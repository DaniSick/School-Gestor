<?php

namespace App\Http\Middleware;

use App\Models\Empresa;
use Illuminate\Http\Request;
use Inertia\Middleware;

class HandleInertiaRequests extends Middleware
{
    protected $rootView = 'app';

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
            // Lightweight company list for the company switcher (id + name only).
            'empresas' => fn () => $user
                ? Empresa::query()->orderBy('nombre')->get(['id', 'nombre'])
                : [],
        ];
    }
}
