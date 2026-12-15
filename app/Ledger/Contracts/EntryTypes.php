<?php

namespace App\Ledger\Contracts;

/** Port: journal entry types (tipos de póliza) of a company. */
interface EntryTypes
{
    /** @return list<array{id: int, tipo: string, descripcion: ?string}> */
    public function all(int $companyId): array;

    /** @return array{id: int, tipo: string, descripcion: ?string} */
    public function find(int $companyId, int $id): array;

    /** @param array<string, mixed> $data */
    public function create(int $companyId, array $data): array;

    /** @param array<string, mixed> $data */
    public function update(int $companyId, int $id, array $data): array;

    public function delete(int $companyId, int $id): void;
}
