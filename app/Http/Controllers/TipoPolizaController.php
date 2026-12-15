<?php

namespace App\Http\Controllers;

use App\Ledger\Contracts\Companies;
use App\Ledger\Contracts\EntryTypes;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Inertia\Inertia;
use Inertia\Response;

class TipoPolizaController extends Controller
{
    private const FIELDS = ['tipo', 'descripcion'];

    public function __construct(private readonly EntryTypes $types, private readonly Companies $companies) {}

    public function index(int $empresa): Response
    {
        return Inertia::render('TiposPolizas/Index', [
            'empresa' => $this->companies->find($empresa),
            'tipos' => $this->types->all($empresa),
        ]);
    }

    public function create(int $empresa): Response
    {
        return Inertia::render('TiposPolizas/Form', ['empresa' => $this->companies->find($empresa)]);
    }

    public function store(Request $request, int $empresa): RedirectResponse
    {
        $this->types->create($empresa, $request->only(self::FIELDS));

        return redirect()->route('empresas.tipos-polizas.index', $empresa)->with('success', 'Tipo de póliza creado con éxito.');
    }

    public function edit(int $empresa, int $tipoPoliza): Response
    {
        return Inertia::render('TiposPolizas/Form', [
            'empresa' => $this->companies->find($empresa),
            'tipo' => $this->types->find($empresa, $tipoPoliza),
        ]);
    }

    public function update(Request $request, int $empresa, int $tipoPoliza): RedirectResponse
    {
        $this->types->update($empresa, $tipoPoliza, $request->only(self::FIELDS));

        return redirect()->route('empresas.tipos-polizas.index', $empresa)->with('success', 'Tipo de póliza actualizado con éxito.');
    }

    public function destroy(int $empresa, int $tipoPoliza): RedirectResponse
    {
        $this->types->delete($empresa, $tipoPoliza);

        return redirect()->route('empresas.tipos-polizas.index', $empresa)->with('success', 'Tipo de póliza eliminado con éxito.');
    }
}
