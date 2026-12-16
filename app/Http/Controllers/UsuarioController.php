<?php

namespace App\Http\Controllers;

use App\Access\SystemRole;
use App\Http\Requests\UsuarioRequest;
use App\Models\User;
use Illuminate\Database\Eloquent\Builder;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Auth;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Log;
use Illuminate\Support\Str;
use Illuminate\Validation\ValidationException;
use Inertia\Inertia;
use Inertia\Response;

/** User management, for super admins. Users are deactivated rather than deleted, so the audit trail keeps its names. */
class UsuarioController extends Controller
{
    public function index(Request $request): Response
    {
        $search = trim($request->string('buscar')->value());
        $users = User::withCount('accesos')
            ->when($search !== '', fn (Builder $query) => $query->where(function (Builder $query) use ($search) {
                foreach (['name', 'ap1', 'ap2', 'email'] as $column) {
                    $query->orWhereLike($column, '%'.addcslashes($search, '%_\\').'%');
                }
            }))
            ->orderBy('name')->orderBy('id')
            ->paginate(20);

        return Inertia::render('Usuarios/Index', [
            'buscar' => $search,
            'usuarios' => [
                'data' => array_map(fn (User $user) => [...$this->view($user), 'empresas' => $user->accesos_count], $users->items()),
                'page' => $users->currentPage(),
                'size' => $users->perPage(),
                'total' => $users->total(),
                'lastPage' => $users->lastPage(),
            ],
        ]);
    }

    public function create(): Response
    {
        return Inertia::render('Usuarios/Form');
    }

    public function store(UsuarioRequest $request): RedirectResponse
    {
        $user = new User;
        $user->forceFill($request->attributesToSave())->save();
        $this->log($request, 'created', $user);

        return redirect()->route('usuarios.index')->with('success', 'Usuario creado con éxito.');
    }

    public function edit(int $usuario): Response
    {
        return Inertia::render('Usuarios/Form', ['usuario' => $this->view(User::findOrFail($usuario))]);
    }

    public function update(UsuarioRequest $request, int $usuario): RedirectResponse
    {
        $user = DB::transaction(function () use ($request, $usuario) {
            // Locked so two super admins cannot demote each other at the same time and leave none.
            $admins = User::where('id_rol', SystemRole::SuperAdmin)->where('activo', true)->orderBy('id')->lockForUpdate()->pluck('id');
            $user = User::findOrFail($usuario);
            $user->forceFill($request->attributesToSave());
            if (! ($user->isSuperAdmin() && $user->activo) && $admins->all() === [$user->id]) {
                throw ValidationException::withMessages(['super_admin' => 'Debe quedar al menos un súper admin activo.']);
            }
            if ($user->isDirty('password') || ! $user->activo) {
                // "Remember me" cookies stop working; open sessions end on their next request.
                $user->setRememberToken(Str::random(60));
            }
            $user->save();

            return $user;
        });
        if ($user->is($request->user())) {
            Auth::setUser($user); // so a super admin who changes their own password keeps this session
        }
        $this->log($request, 'updated', $user);

        return redirect()->route('usuarios.index')->with('success', 'Usuario actualizado con éxito.');
    }

    private function view(User $user): array
    {
        return [
            ...$user->only(['id', 'name', 'ap1', 'ap2', 'email', 'activo']),
            'superAdmin' => $user->isSuperAdmin(),
        ];
    }

    private function log(Request $request, string $action, User $user): void
    {
        Log::info("user.{$action}", ['by' => $request->user()->id, 'user' => $user->id, 'rol' => $user->id_rol->name, 'activo' => $user->activo]);
    }
}
