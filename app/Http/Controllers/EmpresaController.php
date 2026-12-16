<?php

namespace App\Http\Controllers;

use App\Access\CompanyAccess;
use App\Access\CompanyRole;
use App\Ledger\Contracts\Companies;
use App\Ledger\Exceptions\LedgerOutcomeUnknown;
use App\Models\Acceso;
use Illuminate\Database\QueryException;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Inertia\Inertia;
use Inertia\Response;

class EmpresaController extends Controller
{
    private const FIELDS = ['nombre', 'razon_social', 'rfc', 'direccion', 'telefono', 'email', 'representante_legal', 'fecha_creacion', 'estatus'];

    public function __construct(private readonly Companies $companies, private readonly CompanyAccess $access) {}

    public function index(Request $request): Response
    {
        return Inertia::render('Empresas/Index', [
            'empresas' => $this->companies->page(max(1, $request->integer('page', 1)), $this->access->scope($request->user())),
        ]);
    }

    public function create(): Response
    {
        return Inertia::render('Empresas/Form');
    }

    public function store(Request $request): RedirectResponse
    {
        try {
            $id = $this->companies->create($request->only(self::FIELDS))['id'];
        } catch (LedgerOutcomeUnknown) {
            return $this->withoutOwner();
        }

        try {
            DB::transaction(function () use ($request, $id) {
                Acceso::where('empresa_id', $id)->delete(); // a new company cannot have inherited accesses
                Acceso::create(['empresa_id' => $id, 'user_id' => $request->user()->id, 'rol' => CompanyRole::Propietario]);
            });
        } catch (QueryException $e) {
            report($e);

            return $this->withoutOwner();
        }

        return redirect()->route('empresas.index')->with('success', 'Empresa registrada con éxito.');
    }

    /** The company may exist in the core without an owner, so its creator would not find it in the list. */
    private function withoutOwner(): RedirectResponse
    {
        return back()->with('error', 'No pudimos confirmar si la empresa se guardó. Pide al súper administrador que lo revise antes de volver a intentarlo.');
    }

    public function edit(int $empresa): Response
    {
        return Inertia::render('Empresas/Form', ['empresa' => $this->companies->find($empresa)]);
    }

    public function update(Request $request, int $empresa): RedirectResponse
    {
        $this->companies->update($empresa, $request->only(self::FIELDS));

        return redirect()->route('empresas.index')->with('success', 'Empresa actualizada con éxito.');
    }

    public function destroy(int $empresa): RedirectResponse
    {
        $this->companies->delete($empresa);
        Acceso::where('empresa_id', $empresa)->delete();

        return redirect()->route('empresas.index')->with('success', 'Empresa eliminada con éxito.');
    }
}
