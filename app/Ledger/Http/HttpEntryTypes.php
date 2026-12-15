<?php

namespace App\Ledger\Http;

use App\Ledger\Contracts\EntryTypes;

class HttpEntryTypes implements EntryTypes
{
    public function __construct(private readonly LedgerClient $client) {}

    public function all(int $companyId): array
    {
        return $this->client->get("/empresas/{$companyId}/tipos-polizas");
    }

    public function find(int $companyId, int $id): array
    {
        return $this->client->get("/empresas/{$companyId}/tipos-polizas/{$id}");
    }

    public function create(int $companyId, array $data): array
    {
        return $this->client->post("/empresas/{$companyId}/tipos-polizas", $data);
    }

    public function update(int $companyId, int $id, array $data): array
    {
        return $this->client->put("/empresas/{$companyId}/tipos-polizas/{$id}", $data);
    }

    public function delete(int $companyId, int $id): void
    {
        $this->client->command('DELETE', "/empresas/{$companyId}/tipos-polizas/{$id}");
    }
}
