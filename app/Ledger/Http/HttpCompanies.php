<?php

namespace App\Ledger\Http;

use App\Ledger\Contracts\Companies;

class HttpCompanies implements Companies
{
    private const PAGE_SIZE = 20;

    public function __construct(private readonly LedgerClient $client) {}

    public function page(int $page, ?array $ids): array
    {
        if ($ids === []) {
            return ['data' => [], 'page' => 1, 'size' => self::PAGE_SIZE, 'total' => 0, 'lastPage' => 1];
        }
        $result = $this->client->get('/empresas', ['page' => $page, 'size' => self::PAGE_SIZE, ...$this->only($ids)]);

        return [...$result, 'data' => $this->visible($result['data'], $ids)];
    }

    public function options(?array $ids): array
    {
        return $ids === [] ? [] : $this->visible($this->client->get('/empresas/options', $this->only($ids)), $ids);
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

    public function stats(?array $ids): array
    {
        return $ids === [] ? ['empresas' => 0, 'cuentas' => 0, 'polizas' => 0] : $this->client->get('/stats', $this->only($ids));
    }

    /** @param list<int>|null $ids */
    private function only(?array $ids): array
    {
        return $ids === null ? [] : ['ids' => implode(',', $ids)];
    }

    /** A core older than the `ids` filter ignores it and answers every company: never let those through. */
    private function visible(array $companies, ?array $ids): array
    {
        return $ids === null ? $companies : array_values(array_filter($companies, fn (array $c) => in_array($c['id'], $ids, true)));
    }
}
