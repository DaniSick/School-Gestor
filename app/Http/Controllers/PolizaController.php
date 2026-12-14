<?php

namespace App\Http\Controllers;

use App\Http\Requests\PolizaRequest;
use App\Models\ContenedorPoliza;
use App\Models\Empresa;
use App\Services\PolizaService;
use Illuminate\Http\RedirectResponse;
use Inertia\Inertia;
use Inertia\Response;

class PolizaController extends Controller
{
    public function __construct(private readonly PolizaService $polizas) {}

    public function index(Empresa $empresa): Response
    {
        return Inertia::render('Polizas/Index', [
            'empresa' => $empresa->only(['id', 'nombre']),
            'polizas' => $empresa->polizas()
                ->with('tipoPoliza:id,tipo,descripcion')
                ->latest('fecha')->latest('id')
                ->paginate(25),
        ]);
    }

    public function create(Empresa $empresa): Response
    {
        return Inertia::render('Polizas/Form', $this->formProps($empresa));
    }

    public function store(PolizaRequest $request, Empresa $empresa): RedirectResponse
    {
        $this->polizas->create($empresa, $request->validated());

        return redirect()->route('empresas.polizas.index', $empresa)->with('success', 'Póliza registrada con éxito.');
    }

    public function show(Empresa $empresa, ContenedorPoliza $poliza): Response
    {
        return Inertia::render('Polizas/Show', [
            'empresa' => $empresa->only(['id', 'nombre']),
            'poliza' => $poliza->load(['tipoPoliza:id,tipo,descripcion', 'lineasPolizas.cuenta:id,numero,nombre']),
        ]);
    }

    public function edit(Empresa $empresa, ContenedorPoliza $poliza): Response
    {
        return Inertia::render('Polizas/Form', [
            ...$this->formProps($empresa),
            'poliza' => $poliza->load('lineasPolizas:id,contenedor_poliza_id,cuenta_id,descripcion,cargo,abono'),
        ]);
    }

    public function update(PolizaRequest $request, Empresa $empresa, ContenedorPoliza $poliza): RedirectResponse
    {
        $this->polizas->update($poliza, $request->validated());

        return redirect()->route('empresas.polizas.index', $empresa)->with('success', 'Póliza actualizada con éxito.');
    }

    private function formProps(Empresa $empresa): array
    {
        return [
            'empresa' => $empresa->only(['id', 'nombre']),
            'tipos' => $empresa->tipoPolizas()->orderBy('tipo')->get(['id', 'tipo', 'descripcion']),
            'cuentas' => $empresa->cuentas()->where('tipo', 'detalle')->orderBy('numero')->get(['id', 'numero', 'nombre']),
            // Server date in the app timezone, so the default is not shifted by the browser's UTC offset.
            'hoy' => now()->toDateString(),
        ];
    }
}
