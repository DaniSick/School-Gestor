<?php

namespace App\Ledger\Contracts;

/** Port: accounting reports for a period (dates as YYYY-MM-DD). */
interface Reports
{
    /** @return array<string, mixed> */
    public function trialBalance(int $companyId, string $from, string $to, bool $includeIdle): array;

    /** @return array<string, mixed> */
    public function journal(int $companyId, string $from, string $to): array;

    /** PDF bytes. */
    public function trialBalancePdf(int $companyId, string $from, string $to, bool $includeIdle): string;

    /** PDF bytes. */
    public function journalPdf(int $companyId, string $from, string $to): string;
}
