<?php

namespace App\Ledger\Contracts;

/** Port: companies and their overall figures. */
interface Companies
{
    /** @return array{data: list<array<string, mixed>>, page: int, size: int, total: int, lastPage: int} */
    public function page(int $page): array;

    /** @return list<array{id: int, nombre: string}> */
    public function options(): array;

    /** @return array<string, mixed> */
    public function find(int $id): array;

    /** @param array<string, mixed> $data */
    public function create(array $data): array;

    /** @param array<string, mixed> $data */
    public function update(int $id, array $data): array;

    public function delete(int $id): void;

    /** Rebuilds the company's account balances from its posted entries. */
    public function recalculateBalances(int $id): void;

    /** @return array{empresas: int, cuentas: int, polizas: int} */
    public function stats(): array;
}
