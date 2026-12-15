<?php

namespace App\Ledger\Http;

use App\Ledger\Contracts\Reports;

class HttpReports implements Reports
{
    public function __construct(private readonly LedgerClient $client) {}

    public function trialBalance(int $companyId, string $from, string $to, bool $includeIdle): array
    {
        return $this->client->get("/empresas/{$companyId}/balanza", $this->trialBalanceQuery($from, $to, $includeIdle));
    }

    public function journal(int $companyId, string $from, string $to): array
    {
        return $this->client->get("/empresas/{$companyId}/diario", ['desde' => $from, 'hasta' => $to]);
    }

    public function trialBalancePdf(int $companyId, string $from, string $to, bool $includeIdle): string
    {
        return $this->client->pdf("/empresas/{$companyId}/balanza.pdf", $this->trialBalanceQuery($from, $to, $includeIdle));
    }

    public function journalPdf(int $companyId, string $from, string $to): string
    {
        return $this->client->pdf("/empresas/{$companyId}/diario.pdf", ['desde' => $from, 'hasta' => $to]);
    }

    private function trialBalanceQuery(string $from, string $to, bool $includeIdle): array
    {
        return ['desde' => $from, 'hasta' => $to, 'incluirSinMovimientos' => $includeIdle ? 'true' : 'false'];
    }
}
