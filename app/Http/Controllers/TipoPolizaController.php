<?php

namespace App\Http\Controllers;

use App\Http\Requests\TipoPolizaRequest;
use App\Models\Empresa;
use App\Models\TipoPoliza;
use Illuminate\Http\RedirectResponse;
use Inertia\Inertia;
use Inertia\Response;

class TipoPolizaController extends Controller
{
    public function index(Empresa $empresa): Response
    {
        return Inertia::render('TiposPolizas/Index', [
            'empresa' => $empresa->only(['id', 'nombre']),
            'tipos' => $empresa->tipoPolizas()->orderBy('tipo')->get(['id', 'tipo', 'descripcion']),
        ]);
    }

    public function create(Empresa $empresa): Response
    {
        return Inertia::render('TiposPolizas/Form', ['empresa' => $empresa->only(['id', 'nombre'])]);
    }

    public function store(TipoPolizaRequest $request, Empresa $empresa): RedirectResponse
    {
        $empresa->tipoPolizas()->create($request->validated());

        return redirect()->route('empresas.tipos-polizas.index', $empresa)->with('success', 'Tipo de póliza creado con éxito.');
    }

    public function edit(Empresa $empresa, TipoPoliza $tipoPoliza): Response
    {
        return Inertia::render('TiposPolizas/Form', [
            'empresa' => $empresa->only(['id', 'nombre']),
            'tipo' => $tipoPoliza->only(['id', 'tipo', 'descripcion']),
        ]);
    }

    public function update(TipoPolizaRequest $request, Empresa $empresa, TipoPoliza $tipoPoliza): RedirectResponse
    {
        $tipoPoliza->update($request->validated());

        return redirect()->route('empresas.tipos-polizas.index', $empresa)->with('success', 'Tipo de póliza actualizado con éxito.');
    }

    public function destroy(Empresa $empresa, TipoPoliza $tipoPoliza): RedirectResponse
    {
        // The FK cascades to journal entries; never delete a type that is in use.
        if ($empresa->polizas()->where('tipo_poliza_id', $tipoPoliza->id)->exists()) {
            return back()->with('error', 'No se puede eliminar: hay pólizas de este tipo.');
        }

        $tipoPoliza->delete();

        return redirect()->route('empresas.tipos-polizas.index', $empresa)->with('success', 'Tipo de póliza eliminado con éxito.');
    }
}
