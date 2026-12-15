<?php

namespace App\Ledger\Contracts;

/** Port: chart of accounts of a company. */
interface Accounts
{
    /** Whole chart as a flat list. @return list<array<string, mixed>> */
    public function all(int $companyId): array;

    /** @return list<array{id: int, numero: string, nombre: string}> */
    public function options(int $companyId, string $type, ?int $exclude = null): array;

    /** @return array<string, mixed> */
    public function find(int $companyId, int $id): array;

    /** @param array<string, mixed> $data */
    public function create(int $companyId, array $data): array;

    /** @param array<string, mixed> $data */
    public function update(int $companyId, int $id, array $data): array;

    public function delete(int $companyId, int $id): void;
}
