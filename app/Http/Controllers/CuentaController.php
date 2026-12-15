<?php

namespace App\Http\Controllers;

use App\Ledger\Contracts\Accounts;
use App\Ledger\Contracts\Companies;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Inertia\Inertia;
use Inertia\Response;

class CuentaController extends Controller
{
    private const FIELDS = ['numero', 'nombre', 'tipo', 'parent_id'];

    public function __construct(private readonly Accounts $accounts, private readonly Companies $companies) {}

    public function index(int $empresa): Response
    {
        return Inertia::render('Cuentas/Index', [
            'empresa' => $this->companies->find($empresa),
            'cuentas' => $this->accounts->all($empresa),
        ]);
    }

    public function create(int $empresa): Response
    {
        return Inertia::render('Cuentas/Form', [
            'empresa' => $this->companies->find($empresa),
            'padres' => $this->accounts->options($empresa, 'acumulativa'),
        ]);
    }

    public function store(Request $request, int $empresa): RedirectResponse
    {
        $this->accounts->create($empresa, $request->only(self::FIELDS));

        return redirect()->route('empresas.cuentas.index', $empresa)->with('success', 'Cuenta creada con éxito.');
    }

    public function edit(int $empresa, int $cuenta): Response
    {
        return Inertia::render('Cuentas/Form', [
            'empresa' => $this->companies->find($empresa),
            'cuenta' => $this->accounts->find($empresa, $cuenta),
            'padres' => $this->accounts->options($empresa, 'acumulativa', $cuenta),
        ]);
    }

    public function update(Request $request, int $empresa, int $cuenta): RedirectResponse
    {
        $this->accounts->update($empresa, $cuenta, $request->only(self::FIELDS));

        return redirect()->route('empresas.cuentas.index', $empresa)->with('success', 'Cuenta actualizada con éxito.');
    }

    public function destroy(int $empresa, int $cuenta): RedirectResponse
    {
        $this->accounts->delete($empresa, $cuenta);

        return redirect()->route('empresas.cuentas.index', $empresa)->with('success', 'Cuenta eliminada con éxito.');
    }
}
