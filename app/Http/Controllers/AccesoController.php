<?php

namespace App\Http\Controllers;

use App\Access\CompanyAccess;
use App\Access\CompanyRole;
use App\Ledger\Contracts\Companies;
use App\Models\Acceso;
use App\Models\User;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Log;
use Illuminate\Support\Str;
use Illuminate\Validation\Rule;
use Illuminate\Validation\ValidationException;
use Inertia\Inertia;
use Inertia\Response;

/** Who has access to a company, and with which role. */
class AccesoController extends Controller
{
    public function __construct(private readonly Companies $companies, private readonly CompanyAccess $access) {}

    public function index(int $empresa): Response
    {
        return Inertia::render('Accesos/Index', [
            'empresa' => $this->companies->find($empresa),
            'accesos' => Acceso::with('user')->where('empresa_id', $empresa)->get()
                ->sortBy(fn (Acceso $a) => Str::lower($a->user->name))->values()
                ->map(fn (Acceso $a) => [
                    'usuarioId' => $a->user_id,
                    'nombre' => trim("{$a->user->name} {$a->user->ap1}"),
                    'email' => $a->user->email,
                    'activo' => $a->user->activo,
                    'rol' => $a->rol->value,
                ]),
        ]);
    }

    public function store(Request $request, int $empresa): RedirectResponse
    {
        $data = $request->validate([
            'email' => ['required', 'string', 'email'],
            'rol' => ['required', Rule::enum(CompanyRole::class)],
        ]);
        // Grants are kept apart from the core, so make sure the company is really there.
        $this->companies->find($empresa);

        $user = User::where('email', Str::lower($data['email']))->where('activo', true)->first()
            ?? throw ValidationException::withMessages(['email' => 'No hay ningún usuario activo con ese correo. Debe registrarse primero.']);

        $acceso = Acceso::createOrFirst(['empresa_id' => $empresa, 'user_id' => $user->id], ['rol' => $data['rol']]);
        if (! $acceso->wasRecentlyCreated) {
            throw ValidationException::withMessages(['email' => 'Ese usuario ya tiene acceso. Cambia su rol en la lista.']);
        }
        $this->log($request, 'granted', $empresa, $user->id, $data['rol']);

        return back()->with('success', 'Acceso otorgado con éxito.');
    }

    public function update(Request $request, int $empresa, int $usuario): RedirectResponse
    {
        $rol = CompanyRole::from($request->validate(['rol' => ['required', Rule::enum(CompanyRole::class)]])['rol']);

        if (! $this->change($empresa, $usuario, $rol)) {
            return back()->with('error', 'La empresa debe conservar al menos un propietario activo.');
        }
        $this->log($request, 'changed', $empresa, $usuario, $rol->value);

        return $this->done($request, $empresa, 'Rol actualizado con éxito.');
    }

    public function destroy(Request $request, int $empresa, int $usuario): RedirectResponse
    {
        if (! $this->change($empresa, $usuario, null)) {
            return back()->with('error', 'La empresa debe conservar al menos un propietario activo.');
        }
        $this->log($request, 'revoked', $empresa, $usuario);

        return $this->done($request, $empresa, 'Acceso retirado con éxito.');
    }

    /** Changes or removes (null) a role. False when the company would be left without an owner. */
    private function change(int $empresa, int $usuario, ?CompanyRole $rol): bool
    {
        return DB::transaction(function () use ($empresa, $usuario, $rol) {
            // Locks every access of the company, so two owners cannot remove each other at the same time.
            $accesos = Acceso::with('user')->where('empresa_id', $empresa)->orderBy('id')->lockForUpdate()->get();
            $acceso = $accesos->firstWhere('user_id', $usuario) ?? abort(404);

            // A deactivated owner cannot manage the company, so it does not count.
            $others = $accesos->filter(fn (Acceso $a) => $a->rol === CompanyRole::Propietario && $a->user->activo && ! $a->is($acceso));
            if ($acceso->rol === CompanyRole::Propietario && $rol !== CompanyRole::Propietario && $others->isEmpty()) {
                return false;
            }
            $rol ? $acceso->update(['rol' => $rol]) : $acceso->delete();

            return true;
        });
    }

    /** Someone who just gave up their own role can no longer open this page. */
    private function done(Request $request, int $empresa, string $message): RedirectResponse
    {
        $stillOwner = $this->access->role($request->user(), $empresa) === CompanyRole::Propietario;

        return ($stillOwner ? back() : redirect()->route('empresas.index'))->with('success', $message);
    }

    private function log(Request $request, string $action, int $empresa, int $usuario, ?string $rol = null): void
    {
        Log::info("access.{$action}", ['by' => $request->user()->id, 'empresa' => $empresa, 'user' => $usuario, 'rol' => $rol]);
    }
}
