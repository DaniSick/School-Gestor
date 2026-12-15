<?php

namespace App\Http\Controllers;

use App\Ledger\Contracts\Companies;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Inertia\Inertia;
use Inertia\Response;

class EmpresaController extends Controller
{
    private const FIELDS = ['nombre', 'razon_social', 'rfc', 'direccion', 'telefono', 'email', 'representante_legal', 'fecha_creacion', 'estatus'];

    public function __construct(private readonly Companies $companies) {}

    public function index(Request $request): Response
    {
        return Inertia::render('Empresas/Index', [
            'empresas' => $this->companies->page(max(1, $request->integer('page', 1))),
        ]);
    }

    public function create(): Response
    {
        return Inertia::render('Empresas/Form');
    }

    public function store(Request $request): RedirectResponse
    {
        $this->companies->create($request->only(self::FIELDS));

        return redirect()->route('empresas.index')->with('success', 'Empresa registrada con éxito.');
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

        return redirect()->route('empresas.index')->with('success', 'Empresa eliminada con éxito.');
    }
}
