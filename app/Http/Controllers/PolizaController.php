<?php

namespace App\Http\Controllers;

use App\Ledger\Contracts\Accounts;
use App\Ledger\Contracts\Companies;
use App\Ledger\Contracts\EntryTypes;
use App\Ledger\Contracts\JournalEntries;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Arr;
use Inertia\Inertia;
use Inertia\Response;

class PolizaController extends Controller
{
    private const FIELDS = ['tipo_poliza_id', 'descripcion', 'fecha'];

    private const LINE_FIELDS = ['cuenta_id', 'descripcion', 'cargo', 'abono'];

    public function __construct(
        private readonly JournalEntries $entries,
        private readonly Companies $companies,
        private readonly EntryTypes $types,
        private readonly Accounts $accounts,
    ) {}

    public function index(Request $request, int $empresa): Response
    {
        return Inertia::render('Polizas/Index', [
            'empresa' => $this->companies->find($empresa),
            'polizas' => $this->entries->page($empresa, max(1, $request->integer('page', 1))),
        ]);
    }

    public function create(int $empresa): Response
    {
        return Inertia::render('Polizas/Form', $this->formProps($empresa));
    }

    public function store(Request $request, int $empresa): RedirectResponse
    {
        $this->entries->create($empresa, $this->payload($request));

        return redirect()->route('empresas.polizas.index', $empresa)->with('success', 'Póliza registrada con éxito.');
    }

    public function show(int $empresa, int $poliza): Response
    {
        return Inertia::render('Polizas/Show', [
            'empresa' => $this->companies->find($empresa),
            'poliza' => $this->entries->find($empresa, $poliza),
        ]);
    }

    public function edit(int $empresa, int $poliza): Response
    {
        return Inertia::render('Polizas/Form', [
            ...$this->formProps($empresa),
            'poliza' => $this->entries->find($empresa, $poliza),
        ]);
    }

    public function update(Request $request, int $empresa, int $poliza): RedirectResponse
    {
        $this->entries->update($empresa, $poliza, $this->payload($request));

        return redirect()->route('empresas.polizas.index', $empresa)->with('success', 'Póliza actualizada con éxito.');
    }

    /** Forwards only known fields; the accounting core validates them. */
    private function payload(Request $request): array
    {
        $lines = $request->input('lineas');

        return [
            ...$request->only(self::FIELDS),
            'lineas' => is_array($lines)
                ? array_map(fn ($line) => is_array($line) ? Arr::only($line, self::LINE_FIELDS) : $line, array_values($lines))
                : $lines,
        ];
    }

    private function formProps(int $empresa): array
    {
        return [
            'empresa' => $this->companies->find($empresa),
            'tipos' => $this->types->all($empresa),
            'cuentas' => $this->accounts->options($empresa, 'detalle'),
            // Server date in the app timezone, so the default is not shifted by the browser's UTC offset.
            'hoy' => now()->toDateString(),
        ];
    }
}
