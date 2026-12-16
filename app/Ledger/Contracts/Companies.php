<?php

namespace App\Ledger\Contracts;

/**
 * Port: companies and their overall figures. Listings take the ids the user may see: null for every company,
 * an empty list for none.
 */
interface Companies
{
    /** @param list<int>|null $ids @return array{data: list<array<string, mixed>>, page: int, size: int, total: int, lastPage: int} */
    public function page(int $page, ?array $ids): array;

    /** @param list<int>|null $ids @return list<array{id: int, nombre: string}> */
    public function options(?array $ids): array;

    /** @return array<string, mixed> */
    public function find(int $id): array;

    /** @param array<string, mixed> $data */
    public function create(array $data): array;

    /** @param array<string, mixed> $data */
    public function update(int $id, array $data): array;

    public function delete(int $id): void;

    /** Rebuilds the company's account balances from its posted entries. */
    public function recalculateBalances(int $id): void;

    /** @param list<int>|null $ids @return array{empresas: int, cuentas: int, polizas: int} */
    public function stats(?array $ids): array;
}
