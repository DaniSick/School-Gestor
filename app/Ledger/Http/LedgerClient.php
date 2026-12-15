<?php

namespace App\Ledger\Http;

use App\Ledger\Exceptions\LedgerException;
use App\Ledger\Exceptions\LedgerNotFound;
use App\Ledger\Exceptions\LedgerOutcomeUnknown;
use App\Ledger\Exceptions\LedgerRejected;
use App\Ledger\Exceptions\LedgerUnavailable;
use App\Ledger\Exceptions\LedgerValidationFailed;
use Illuminate\Contracts\Auth\Factory as Auth;
use Illuminate\Http\Client\ConnectionException;
use Illuminate\Http\Client\Factory as Http;
use Illuminate\Http\Client\PendingRequest;
use Illuminate\Http\Client\RequestException;
use Illuminate\Http\Client\Response;
use RuntimeException;
use Throwable;

/**
 * HTTP transport to the Java accounting core (services/ledger-core), shared by the port adapters.
 * API contract: contracts/ledger-core.openapi.yaml.
 */
class LedgerClient
{
    /** Longer than the core's own lock timeout (5 s), so a busy company is answered instead of cut off. */
    private const WRITE_TIMEOUT = 20;

    public function __construct(private readonly Http $http, private readonly Auth $auth) {}

    public function get(string $path, array $query = []): array
    {
        return $this->json($this->send('GET', $path, ['query' => $query]));
    }

    public function pdf(string $path, array $query): string
    {
        return $this->send('GET', $path, ['query' => $query], 'application/pdf')->body();
    }

    public function post(string $path, array $data): array
    {
        return $this->json($this->send('POST', $path, ['json' => $data]));
    }

    public function put(string $path, array $data): array
    {
        return $this->json($this->send('PUT', $path, ['json' => $data]));
    }

    /** For operations that answer 204 No Content. */
    public function command(string $method, string $path, int $timeout = self::WRITE_TIMEOUT): void
    {
        $this->send($method, $path, timeout: $timeout);
    }

    private function send(string $method, string $path, array $options = [], string $accept = 'application/json', int $timeout = self::WRITE_TIMEOUT): Response
    {
        try {
            $response = $this->request($method, $timeout)->accept($accept)->send($method, '/api/v1'.$path, $options);
        } catch (ConnectionException $e) {
            throw $this->noAnswer($method, $e);
        }

        return $response->successful() ? $response : throw $this->failure($method, $response);
    }

    private function request(string $method, int $writeTimeout): PendingRequest
    {
        $url = config('services.ledger_core.url');
        $token = config('services.ledger_core.token');

        if (! $url || ! $token) {
            throw new LedgerUnavailable(new RuntimeException('LEDGER_CORE_URL and LEDGER_CORE_TOKEN must be set.'));
        }

        $request = $this->http->baseUrl($url)
            ->withHeaders(array_filter(['X-Service-Token' => $token, 'X-User-Id' => (string) $this->auth->guard()->id()]))
            ->connectTimeout(3)
            ->timeout($method === 'GET' ? (int) config('services.ledger_core.timeout', 8) : $writeTimeout);

        // Only reads are retried: repeating a write whose answer was lost could post an entry twice.
        return $method === 'GET'
            ? $request->retry(2, 200, fn (Throwable $e) => $e instanceof ConnectionException
                || ($e instanceof RequestException && $e->response->serverError()), throw: false)
            : $request;
    }

    private function noAnswer(string $method, ?Throwable $cause): LedgerException
    {
        return $method === 'GET' ? new LedgerUnavailable($cause) : new LedgerOutcomeUnknown($cause);
    }

    private function failure(string $method, Response $response): LedgerException
    {
        $message = $response->json('message');
        $fields = $response->json('fields');

        return match (true) {
            ! is_string($message) => $this->noAnswer($method, $response->toException()),
            $response->status() === 400 && is_array($fields) && $fields !== [] => new LedgerValidationFailed($message, $fields),
            $response->status() === 404 => new LedgerNotFound($message),
            in_array($response->status(), [400, 409], true) => new LedgerRejected($message),
            default => new LedgerUnavailable($response->toException()),
        };
    }

    private function json(Response $response): array
    {
        $data = $response->json();

        return is_array($data) ? $data : throw new LedgerUnavailable(new RuntimeException('The accounting core did not answer JSON.'));
    }
}
