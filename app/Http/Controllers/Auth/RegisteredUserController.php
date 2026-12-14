<?php

namespace App\Http\Controllers\Auth;

use App\Http\Controllers\Controller;
use App\Http\Requests\Auth\RegisterRequest;
use App\Models\User;
use Illuminate\Http\RedirectResponse;
use Inertia\Inertia;
use Inertia\Response;

class RegisteredUserController extends Controller
{
    public function create(): Response
    {
        return Inertia::render('Auth/Register');
    }

    public function store(RegisterRequest $request): RedirectResponse
    {
        // Role is never mass-assignable; new users get the database default (User).
        User::create($request->safe()->except('password') + [
            'password' => $request->validated('password'),
        ]);

        return redirect()->route('login')
            ->with('success', 'Usuario registrado con éxito. Por favor, inicia sesión.');
    }
}
