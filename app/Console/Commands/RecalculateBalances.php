<?php

namespace App\Console\Commands;

use App\Ledger\Contracts\Companies;
use App\Ledger\Exceptions\LedgerException;
use Illuminate\Console\Attributes\Description;
use Illuminate\Console\Attributes\Signature;
use Illuminate\Console\Command;

#[Signature('ledger:recalculate-balances {empresa? : Company id (all companies when omitted)}')]
#[Description('Ask the accounting core to rebuild account balances from posted journal lines')]
class RecalculateBalances extends Command
{
    public function handle(Companies $companies): int
    {
        $ids = $this->argument('empresa') !== null
            ? [(int) $this->argument('empresa')]
            : array_column($companies->options(null), 'id');

        $failed = 0;
        foreach ($ids as $id) {
            try {
                $companies->recalculateBalances($id);
                $this->line("Recalculated company {$id}");
            } catch (LedgerException $e) {
                $failed++;
                $this->error("Company {$id}: {$e->getMessage()}");
            }
        }

        $this->info((count($ids) - $failed).' of '.count($ids).' company(ies) recalculated.');

        return $failed === 0 ? self::SUCCESS : self::FAILURE;
    }
}
