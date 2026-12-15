<?php

namespace Tests\Feature;

use Illuminate\Http\Client\Request;
use Illuminate\Support\Facades\Http;
use Inertia\Testing\AssertableInertia as Assert;
use Tests\TestCase;

class ReporteTest extends TestCase
{
    private const PERIOD = ['desde' => '2026-01-01', 'hasta' => '2026-01-31'];

    private array $header = ['empresa' => ['id' => 1, 'nombre' => 'Acme', 'rfc' => 'ACM010101AB1'], 'desde' => '2026-01-01', 'hasta' => '2026-01-31'];

    protected function setUp(): void
    {
        parent::setUp();
        $this->signIn();
    }

    public function test_report_pages_render_the_answer_of_the_core(): void
    {
        $this->ledger('GET', '/empresas/1/balanza', $this->header + ['cuentas' => [], 'totales' => ['cargosPeriodo' => '0.00', 'abonosPeriodo' => '0.00', 'saldo' => '0.00']]);
        $this->ledger('GET', '/empresas/1/diario', $this->header + ['polizas' => [], 'totales' => ['cargos' => '0.00', 'abonos' => '0.00']]);

        $this->get(route('empresas.reportes.index', 1))->assertInertia(fn (Assert $page) => $page->component('Reportes/Index')->has('defaults.desde'));
        $this->get(route('empresas.reportes.balanza', [1, ...self::PERIOD, 'incluirSinMovimientos' => 1]))
            ->assertInertia(fn (Assert $page) => $page->component('Reportes/Balanza')->where('reporte.desde', '2026-01-01'));
        $this->get(route('empresas.reportes.diario', [1, ...self::PERIOD]))
            ->assertInertia(fn (Assert $page) => $page->component('Reportes/Diario'));

        Http::assertSent(fn (Request $request) => str_contains($request->url(), 'balanza') && $request['incluirSinMovimientos'] === 'true');
    }

    public function test_pdfs_are_downloads(): void
    {
        $this->ledgerRaw('GET', '/empresas/1/balanza.pdf', '%PDF-1.7 a');
        $this->ledgerRaw('GET', '/empresas/1/diario.pdf', '%PDF-1.7 b');

        $this->get(route('empresas.reportes.balanza.pdf', [1, ...self::PERIOD]))->assertOk()
            ->assertHeader('Content-Type', 'application/pdf')->assertDownload('balanza_1_2026-01-01_2026-01-31.pdf');
        $this->get(route('empresas.reportes.diario.pdf', [1, ...self::PERIOD]))->assertDownload('libro_diario_1_2026-01-01_2026-01-31.pdf');
    }

    public function test_invalid_periods_never_reach_the_core(): void
    {
        $url = fn (string $from, string $to) => route('empresas.reportes.diario', [1, 'desde' => $from, 'hasta' => $to]);

        $this->get($url('2026-02-01', '2026-01-01'))->assertSessionHasErrors('hasta');
        $this->get($url('2025-01-01', '2026-01-02'))->assertSessionHasErrors('hasta'); // 367 days, both ends included
        $this->get($url('ayer', '2026-01-01'))->assertSessionHasErrors('desde');

        $this->assertSame(0, $this->ledgerCalls('GET', '/empresas/1/diario'));
    }
}
