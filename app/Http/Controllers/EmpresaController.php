<?php

namespace App\Http\Controllers;

use App\Http\Requests\EmpresaRequest;
use App\Models\Empresa;
use Illuminate\Http\RedirectResponse;
use Illuminate\Support\Facades\DB;
use Inertia\Inertia;
use Inertia\Response;

class EmpresaController extends Controller
{
    public function index(): Response
    {
        return Inertia::render('Empresas/Index', [
            'empresas' => Empresa::query()->orderBy('nombre')->paginate(20),
        ]);
    }

    public function create(): Response
    {
        return Inertia::render('Empresas/Form');
    }

    public function store(EmpresaRequest $request): RedirectResponse
    {
        DB::transaction(function () use ($request) {
            // Default journal types are created by the Empresa "created" model event.
            $empresa = Empresa::create($request->validated());
            $empresa->cargarCuentasPredeterminadas();
        });

        return redirect()->route('empresas.index')->with('success', 'Empresa registrada con éxito.');
    }

    public function edit(Empresa $empresa): Response
    {
        return Inertia::render('Empresas/Form', ['empresa' => $empresa]);
    }

    public function update(EmpresaRequest $request, Empresa $empresa): RedirectResponse
    {
        $empresa->update($request->validated());

        return redirect()->route('empresas.index')->with('success', 'Empresa actualizada con éxito.');
    }

    public function destroy(Empresa $empresa): RedirectResponse
    {
        $empresa->delete();

        return redirect()->route('empresas.index')->with('success', 'Empresa eliminada con éxito.');
    }
}
