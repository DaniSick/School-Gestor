<?php

namespace App\Http\Controllers;

use App\Http\Requests\ReporteRequest;
use App\Models\Empresa;
use App\Services\Reports\ReportsClient;
use App\Services\Reports\ReportsUnavailableException;
use Illuminate\Http\RedirectResponse;
use Inertia\Inertia;
use Inertia\Response;
use Symfony\Component\HttpFoundation\Response as HttpResponse;

class ReporteController extends Controller
{
    public function __construct(private readonly ReportsClient $reports) {}

    public function index(Empresa $empresa): Response
    {
        return Inertia::render('Reportes/Index', [
            'empresa' => $empresa->only(['id', 'nombre']),
            'defaults' => [
                'desde' => now()->startOfMonth()->toDateString(),
                'hasta' => now()->toDateString(),
            ],
        ]);
    }

    public function balanza(ReporteRequest $request, Empresa $empresa): Response|RedirectResponse
    {
        return $this->render($empresa, 'Reportes/Balanza', fn () => $this->reports->balanza(
            $empresa,
            $request->validated('desde'),
            $request->validated('hasta'),
            $request->boolean('incluirSinMovimientos'),
        ));
    }

    public function diario(ReporteRequest $request, Empresa $empresa): Response|RedirectResponse
    {
        return $this->render($empresa, 'Reportes/Diario', fn () => $this->reports->diario(
            $empresa,
            $request->validated('desde'),
            $request->validated('hasta'),
        ));
    }

    public function pdf(ReporteRequest $request, Empresa $empresa, string $reporte): HttpResponse
    {
        abort_unless(in_array($reporte, ['balanza', 'diario'], true), 404);

        try {
            $pdf = $this->reports->pdf($empresa, $reporte, $request->validated());
        } catch (ReportsUnavailableException $e) {
            return back()->with('error', $e->getMessage());
        }

        $name = $reporte === 'balanza' ? 'balanza' : 'libro_diario';
        $filename = "{$name}_{$empresa->id}_{$request->validated('desde')}_{$request->validated('hasta')}.pdf";

        return response($pdf, 200, [
            'Content-Type' => 'application/pdf',
            'Content-Disposition' => "attachment; filename=\"{$filename}\"",
        ]);
    }

    private function render(Empresa $empresa, string $page, callable $fetch): Response|RedirectResponse
    {
        try {
            $reporte = $fetch();
        } catch (ReportsUnavailableException $e) {
            return redirect()->route('empresas.reportes.index', $empresa)->with('error', $e->getMessage());
        }

        return Inertia::render($page, [
            'empresa' => $empresa->only(['id', 'nombre']),
            'reporte' => $reporte,
            'filtros' => request()->only(['desde', 'hasta', 'incluirSinMovimientos']),
        ]);
    }
}
