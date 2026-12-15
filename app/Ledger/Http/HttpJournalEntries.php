<?php

namespace App\Ledger\Http;

use App\Ledger\Contracts\JournalEntries;

class HttpJournalEntries implements JournalEntries
{
    public function __construct(private readonly LedgerClient $client) {}

    public function page(int $companyId, int $page): array
    {
        return $this->client->get("/empresas/{$companyId}/polizas", ['page' => $page, 'size' => 25]);
    }

    public function find(int $companyId, int $id): array
    {
        return $this->client->get("/empresas/{$companyId}/polizas/{$id}");
    }

    public function create(int $companyId, array $data): array
    {
        return $this->client->post("/empresas/{$companyId}/polizas", $data);
    }

    public function update(int $companyId, int $id, array $data): array
    {
        return $this->client->put("/empresas/{$companyId}/polizas/{$id}", $data);
    }
}
