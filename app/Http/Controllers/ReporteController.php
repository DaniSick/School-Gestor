<?php

namespace App\Http\Controllers;

use App\Http\Requests\ReporteRequest;
use App\Ledger\Contracts\Companies;
use App\Ledger\Contracts\Reports;
use Illuminate\Http\Response as HttpResponse;
use Inertia\Inertia;
use Inertia\Response;

class ReporteController extends Controller
{
    public function __construct(private readonly Reports $reports, private readonly Companies $companies) {}

    public function index(int $empresa): Response
    {
        return Inertia::render('Reportes/Index', [
            'empresa' => $this->companies->find($empresa),
            'defaults' => [
                'desde' => now()->startOfMonth()->toDateString(),
                'hasta' => now()->toDateString(),
            ],
        ]);
    }

    public function balanza(ReporteRequest $request, int $empresa): Response
    {
        return $this->page('Reportes/Balanza', $request, $this->reports->trialBalance(
            $empresa, $request->desde(), $request->hasta(), $request->incluirSinMovimientos(),
        ));
    }

    public function diario(ReporteRequest $request, int $empresa): Response
    {
        return $this->page('Reportes/Diario', $request, $this->reports->journal($empresa, $request->desde(), $request->hasta()));
    }

    public function balanzaPdf(ReporteRequest $request, int $empresa): HttpResponse
    {
        return $this->download('balanza', $request, $empresa, $this->reports->trialBalancePdf(
            $empresa, $request->desde(), $request->hasta(), $request->incluirSinMovimientos(),
        ));
    }

    public function diarioPdf(ReporteRequest $request, int $empresa): HttpResponse
    {
        return $this->download('libro_diario', $request, $empresa, $this->reports->journalPdf($empresa, $request->desde(), $request->hasta()));
    }

    private function page(string $component, ReporteRequest $request, array $report): Response
    {
        return Inertia::render($component, [
            'empresa' => $report['empresa'],
            'reporte' => $report,
            'filtros' => $request->only(['desde', 'hasta', 'incluirSinMovimientos']),
        ]);
    }

    private function download(string $name, ReporteRequest $request, int $empresa, string $pdf): HttpResponse
    {
        return response($pdf, 200, [
            'Content-Type' => 'application/pdf',
            'Content-Disposition' => "attachment; filename=\"{$name}_{$empresa}_{$request->desde()}_{$request->hasta()}.pdf\"",
        ]);
    }
}
