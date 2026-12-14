<?php

namespace Tests\Feature;

use App\Models\Empresa;
use Illuminate\Http\Client\Request;
use Illuminate\Support\Facades\Http;
use Inertia\Testing\AssertableInertia as Assert;
use Tests\TestCase;

class ReporteTest extends TestCase
{
    private Empresa $empresa;

    protected function setUp(): void
    {
        parent::setUp();
        $this->signIn();
        $this->empresa = Empresa::factory()->create();
        config(['services.reports.url' => 'http://reports:8080', 'services.reports.token' => 'test-token']);
    }

    public function test_balanza_is_fetched_from_the_reports_service_with_the_service_token(): void
    {
        Http::fake(['reports:8080/*' => Http::response(['desde' => '2026-01-01', 'hasta' => '2026-01-31', 'cuentas' => [], 'totales' => []])]);

        $this->get(route('empresas.reportes.balanza', [$this->empresa, 'desde' => '2026-01-01', 'hasta' => '2026-01-31', 'incluirSinMovimientos' => 1]))
            ->assertInertia(fn (Assert $page) => $page->component('Reportes/Balanza')->where('reporte.desde', '2026-01-01'));

        Http::assertSent(fn (Request $request) => $request->hasHeader('X-Service-Token', 'test-token')
            && str_contains($request->url(), "/api/v1/empresas/{$this->empresa->id}/balanza")
            && $request['incluirSinMovimientos'] === 'true');
    }

    public function test_invalid_ranges_never_reach_the_service(): void
    {
        Http::fake();

        $this->get(route('empresas.reportes.diario', [$this->empresa, 'desde' => '2026-02-01', 'hasta' => '2026-01-01']))
            ->assertSessionHasErrors('hasta');
        $this->get(route('empresas.reportes.diario', [$this->empresa, 'desde' => '2024-01-01', 'hasta' => '2026-01-01']))
            ->assertSessionHasErrors('hasta');

        Http::assertNothingSent();
    }

    public function test_service_outage_redirects_with_a_friendly_error(): void
    {
        Http::fake(['*' => Http::response('boom', 503)]);

        $this->get(route('empresas.reportes.diario', [$this->empresa, 'desde' => '2026-01-01', 'hasta' => '2026-01-31']))
            ->assertRedirect(route('empresas.reportes.index', $this->empresa))
            ->assertSessionHas('error', 'El servicio de reportes no está disponible.');
    }

    public function test_pdf_is_proxied_as_a_download(): void
    {
        Http::fake(['*' => Http::response('%PDF-1.7 fake', 200, ['Content-Type' => 'application/pdf'])]);

        $this->get(route('empresas.reportes.pdf', [$this->empresa, 'balanza', 'desde' => '2026-01-01', 'hasta' => '2026-01-31']))
            ->assertOk()
            ->assertHeader('Content-Type', 'application/pdf')
            ->assertDownload("balanza_{$this->empresa->id}_2026-01-01_2026-01-31.pdf");
    }

    public function test_client_errors_are_not_retried(): void
    {
        Http::fake(['*' => Http::response(['error' => 'unauthorized'], 401)]);

        $this->get(route('empresas.reportes.diario', [$this->empresa, 'desde' => '2026-01-01', 'hasta' => '2026-01-31']))
            ->assertSessionHas('error');

        Http::assertSentCount(1);
    }

    public function test_server_errors_are_retried(): void
    {
        Http::fake(['*' => Http::response('down', 503)]);

        $this->get(route('empresas.reportes.diario', [$this->empresa, 'desde' => '2026-01-01', 'hasta' => '2026-01-31']));

        Http::assertSentCount(2);
    }

    public function test_non_json_success_response_is_handled(): void
    {
        Http::fake(['*' => Http::response('<html>proxy page</html>', 200)]);

        $this->get(route('empresas.reportes.balanza', [$this->empresa, 'desde' => '2026-01-01', 'hasta' => '2026-01-31']))
            ->assertRedirect(route('empresas.reportes.index', $this->empresa))
            ->assertSessionHas('error');
    }
}
