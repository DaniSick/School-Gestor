<?php

namespace App\Ledger\Http;

use App\Ledger\Contracts\Companies;

class HttpCompanies implements Companies
{
    public function __construct(private readonly LedgerClient $client) {}

    public function page(int $page): array
    {
        return $this->client->get('/empresas', ['page' => $page, 'size' => 20]);
    }

    public function options(): array
    {
        return $this->client->get('/empresas/options');
    }

    public function find(int $id): array
    {
        return $this->client->get("/empresas/{$id}");
    }

    public function create(array $data): array
    {
        return $this->client->post('/empresas', $data);
    }

    public function update(int $id, array $data): array
    {
        return $this->client->put("/empresas/{$id}", $data);
    }

    public function delete(int $id): void
    {
        $this->client->command('DELETE', "/empresas/{$id}");
    }

    public function recalculateBalances(int $id): void
    {
        // Walks every posted line of the company; only used from the console.
        $this->client->command('POST', "/empresas/{$id}/balances/recalculate", timeout: 300);
    }

    public function stats(): array
    {
        return $this->client->get('/stats');
    }
}
