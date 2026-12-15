<?php

namespace Tests\Support;

use Illuminate\Http\Client\Request;
use Illuminate\Support\Facades\Http;

/**
 * Stands in for the Java accounting core. Every request our client sends and every answer a test
 * makes up is validated against the OpenAPI contract, so a fake cannot lie about the real service.
 */
trait FakesLedger
{
    /** @var array<string, array{0: int, 1: mixed, 2: bool}> */
    private array $ledgerStubs = [];

    /** @var list<string> */
    private array $contractProblems = [];

    protected array $company = [
        'id' => 1, 'nombre' => 'Acme', 'razonSocial' => 'Acme S.A. de C.V.', 'rfc' => 'ACM010101AB1', 'direccion' => 'Calle 1',
        'telefono' => '5550000000', 'email' => 'acme@example.com', 'representanteLegal' => 'Juan', 'fechaCreacion' => '2020-01-01', 'estatus' => true,
    ];

    protected function setUpFakesLedger(): void
    {
        config(['services.ledger_core' => ['url' => 'http://ledger-core:8080', 'token' => 'test-token', 'timeout' => 1]]);

        $this->ledger('GET', '/empresas/options', [['id' => 1, 'nombre' => 'Acme']]);
        $this->ledger('GET', '/empresas/1', $this->company);

        Http::preventStrayRequests();
        Http::fake(function (Request $request) {
            $path = (string) parse_url($request->url(), PHP_URL_PATH);
            array_push($this->contractProblems, ...LedgerContract::load()->checkRequest($request));
            if (! $request->hasHeader('X-Service-Token', 'test-token')) {
                $this->contractProblems[] = "{$path}: missing service token";
            }
            if (! $stub = $this->ledgerStubs["{$request->method()} {$path}"] ?? null) {
                $this->contractProblems[] = "{$request->method()} {$path} was called but not stubbed";

                return Http::response(null, 500);
            }

            return Http::response($stub[1], $stub[0]);
        });

        $this->beforeApplicationDestroyed(fn () => $this->assertSame([], $this->contractProblems, 'Contract violations'));
    }

    /** Stubs an answer that must respect the contract. */
    protected function ledger(string $method, string $path, mixed $body = null, int $status = 200): void
    {
        array_push($this->contractProblems, ...LedgerContract::load()->checkResponse($method, "/api/v1{$path}", $status, $body));
        $this->ledgerStubs["{$method} /api/v1{$path}"] = [$status, $body];
    }

    protected function ledgerError(string $method, string $path, int $status, string $error, string $message, ?array $fields = null): void
    {
        $this->ledger($method, $path, array_filter(compact('error', 'message', 'fields')), $status);
    }

    /** Stubs something outside the contract: an outage, a proxy page, PDF bytes. */
    protected function ledgerRaw(string $method, string $path, ?string $body, int $status = 200): void
    {
        $this->ledgerStubs["{$method} /api/v1{$path}"] = [$status, $body];
    }

    protected function assertLedgerReceived(string $method, string $path, ?array $body = null): void
    {
        Http::assertSent(fn (Request $request) => $request->method() === $method
            && parse_url($request->url(), PHP_URL_PATH) === "/api/v1{$path}"
            && ($body === null || $request->data() === $body));
    }

    protected function ledgerCalls(string $method, string $path): int
    {
        return Http::recorded(fn (Request $request) => $request->method() === $method
            && parse_url($request->url(), PHP_URL_PATH) === "/api/v1{$path}")->count();
    }
}
