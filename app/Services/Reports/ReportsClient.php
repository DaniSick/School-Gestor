<?php

namespace App\Services\Reports;

use App\Models\Empresa;
use Illuminate\Http\Client\ConnectionException;
use Illuminate\Http\Client\PendingRequest;
use Illuminate\Http\Client\RequestException;
use Illuminate\Http\Client\Response;
use Illuminate\Support\Facades\Http;

/**
 * HTTP client for the Spring Boot reporting service (services/reports).
 * The service is the single source of truth for report calculations and PDFs.
 */
class ReportsClient
{
    public function balanza(Empresa $empresa, string $desde, string $hasta, bool $incluirSinMovimientos): array
    {
        return $this->json($this->send("/api/v1/empresas/{$empresa->id}/balanza", [
            'desde' => $desde,
            'hasta' => $hasta,
            'incluirSinMovimientos' => $incluirSinMovimientos ? 'true' : 'false',
        ]));
    }

    public function diario(Empresa $empresa, string $desde, string $hasta): array
    {
        return $this->json($this->send("/api/v1/empresas/{$empresa->id}/diario", compact('desde', 'hasta')));
    }

    /** Raw PDF bytes for "balanza" or "diario". */
    public function pdf(Empresa $empresa, string $reporte, array $query): string
    {
        return $this->send("/api/v1/empresas/{$empresa->id}/{$reporte}.pdf", $query, 'application/pdf')->body();
    }

    private function json(Response $response): array
    {
        $data = $response->json();

        if (! is_array($data)) {
            throw new ReportsUnavailableException('El servicio de reportes devolvió una respuesta inválida.');
        }

        return $data;
    }

    private function send(string $path, array $query, string $accept = 'application/json'): Response
    {
        try {
            return $this->http()->accept($accept)->get($path, $query)->throw();
        } catch (ConnectionException|RequestException $e) {
            report($e);

            throw new ReportsUnavailableException('El servicio de reportes no está disponible.', previous: $e);
        }
    }

    private function http(): PendingRequest
    {
        $url = config('services.reports.url');
        $token = config('services.reports.token');

        if (! $url || ! $token) {
            throw new ReportsUnavailableException('El servicio de reportes no está configurado.');
        }

        return Http::baseUrl($url)
            ->withHeaders(['X-Service-Token' => $token])
            ->connectTimeout(3)
            // 2 attempts x (3s connect + timeout) must stay below PHP max_execution_time.
            ->timeout((int) config('services.reports.timeout', 8))
            // Two attempts in total; retry only transient failures (network, 5xx): a 4xx will not fix itself.
            ->retry(2, 200, fn (\Throwable $e) => $e instanceof ConnectionException
                || ($e instanceof RequestException && $e->response->serverError()), throw: false);
    }
}
