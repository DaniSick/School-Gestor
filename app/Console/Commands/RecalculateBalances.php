<?php

namespace App\Console\Commands;

use App\Models\Empresa;
use App\Services\AccountBalances;
use Illuminate\Console\Attributes\Description;
use Illuminate\Console\Attributes\Signature;
use Illuminate\Console\Command;

#[Signature('ledger:recalculate-balances {empresa? : Company id (all companies when omitted)}')]
#[Description('Rebuild account balances (cargo/haber, rolled up to ancestors) from posted journal lines')]
class RecalculateBalances extends Command
{
    public function handle(AccountBalances $balances): int
    {
        $query = Empresa::query()->when($this->argument('empresa'), fn ($q, $id) => $q->whereKey($id));

        $count = 0;
        $query->lazyById()->each(function (Empresa $empresa) use ($balances, &$count) {
            $balances->recalculate($empresa);
            $this->line("Recalculated: {$empresa->nombre}");
            $count++;
        });

        $this->info("{$count} company(ies) recalculated.");

        return self::SUCCESS;
    }
}
