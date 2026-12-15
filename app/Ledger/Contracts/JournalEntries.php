<?php

namespace App\Ledger\Contracts;

/** Port: journal entries (pólizas). Posted entries are corrected by editing, never deleted. */
interface JournalEntries
{
    /** @return array{data: list<array<string, mixed>>, page: int, size: int, total: int, lastPage: int} */
    public function page(int $companyId, int $page): array;

    /** Entry with its lines. @return array<string, mixed> */
    public function find(int $companyId, int $id): array;

    /** @param array<string, mixed> $data */
    public function create(int $companyId, array $data): array;

    /** @param array<string, mixed> $data */
    public function update(int $companyId, int $id, array $data): array;
}
