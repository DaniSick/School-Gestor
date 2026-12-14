<?php

namespace App\Http\Controllers;

use App\Http\Requests\CuentaRequest;
use App\Models\Cuenta;
use App\Models\Empresa;
use App\Models\LineaPoliza;
use App\Services\AccountBalances;
use Illuminate\Http\RedirectResponse;
use Illuminate\Support\Facades\DB;
use Inertia\Inertia;
use Inertia\Response;

class CuentaController extends Controller
{
    public function index(Empresa $empresa): Response
    {
        // One query for the whole chart; the tree is assembled client-side.
        return Inertia::render('Cuentas/Index', [
            'empresa' => $empresa->only(['id', 'nombre']),
            'cuentas' => $empresa->cuentas()
                ->orderBy('numero')
                ->get(['id', 'parent_id', 'numero', 'nombre', 'tipo', 'cargo', 'haber']),
        ]);
    }

    public function create(Empresa $empresa): Response
    {
        return Inertia::render('Cuentas/Form', [
            'empresa' => $empresa->only(['id', 'nombre']),
            'padres' => $this->parentOptions($empresa),
        ]);
    }

    public function store(CuentaRequest $request, Empresa $empresa): RedirectResponse
    {
        $empresa->cuentas()->create($request->validated());

        return redirect()->route('empresas.cuentas.index', $empresa)->with('success', 'Cuenta creada con éxito.');
    }

    public function edit(Empresa $empresa, Cuenta $cuenta): Response
    {
        return Inertia::render('Cuentas/Form', [
            'empresa' => $empresa->only(['id', 'nombre']),
            'cuenta' => $cuenta->only(['id', 'numero', 'nombre', 'tipo', 'parent_id']),
            'padres' => $this->parentOptions($empresa, $cuenta),
        ]);
    }

    public function update(CuentaRequest $request, Empresa $empresa, Cuenta $cuenta, AccountBalances $balances): RedirectResponse
    {
        $data = $request->validated();
        $tipo = $data['tipo'];

        if ($tipo !== $cuenta->tipo && $cuenta->lineasPolizas()->exists()) {
            return back()->with('error', 'No se puede cambiar el tipo de una cuenta con movimientos.');
        }
        if ($tipo === 'detalle' && $cuenta->children()->exists()) {
            return back()->with('error', 'Una cuenta con subcuentas debe ser acumulativa.');
        }

        $parentChanged = (int) ($data['parent_id'] ?? 0) !== (int) $cuenta->parent_id;

        DB::transaction(function () use ($cuenta, $data, $parentChanged, $balances, $empresa) {
            $cuenta->update($data);

            // Re-parenting moves the branch's rolled-up amounts between ancestors.
            if ($parentChanged) {
                $balances->recalculate($empresa);
            }
        });

        return redirect()->route('empresas.cuentas.index', $empresa)->with('success', 'Cuenta actualizada con éxito.');
    }

    public function destroy(Empresa $empresa, Cuenta $cuenta): RedirectResponse
    {
        // Deleting cascades to sub-accounts and journal lines in the DB, which would silently
        // corrupt posted entries and balances. Only allow deleting unused branches.
        $branchIds = [$cuenta->id, ...$cuenta->descendantIds()];

        if (LineaPoliza::whereIn('cuenta_id', $branchIds)->exists()) {
            return back()->with('error', 'No se puede eliminar: la cuenta o sus subcuentas tienen movimientos.');
        }

        $cuenta->delete();

        return redirect()->route('empresas.cuentas.index', $empresa)->with('success', 'Cuenta eliminada con éxito.');
    }

    private function parentOptions(Empresa $empresa, ?Cuenta $except = null)
    {
        return $empresa->cuentas()
            ->where('tipo', 'acumulativa')
            ->when($except, fn ($q) => $q->whereKeyNot($except->id))
            ->orderBy('numero')
            ->get(['id', 'numero', 'nombre']);
    }
}
