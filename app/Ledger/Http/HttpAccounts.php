<?php

namespace App\Ledger\Http;

use App\Ledger\Contracts\Accounts;

class HttpAccounts implements Accounts
{
    public function __construct(private readonly LedgerClient $client) {}

    public function all(int $companyId): array
    {
        return $this->client->get("/empresas/{$companyId}/cuentas");
    }

    public function options(int $companyId, string $type, ?int $exclude = null): array
    {
        return $this->client->get("/empresas/{$companyId}/cuentas/options", array_filter(['tipo' => $type, 'exclude' => $exclude]));
    }

    public function find(int $companyId, int $id): array
    {
        return $this->client->get("/empresas/{$companyId}/cuentas/{$id}");
    }

    public function create(int $companyId, array $data): array
    {
        return $this->client->post("/empresas/{$companyId}/cuentas", $data);
    }

    public function update(int $companyId, int $id, array $data): array
    {
        return $this->client->put("/empresas/{$companyId}/cuentas/{$id}", $data);
    }

    public function delete(int $companyId, int $id): void
    {
        $this->client->command('DELETE', "/empresas/{$companyId}/cuentas/{$id}");
    }
}
