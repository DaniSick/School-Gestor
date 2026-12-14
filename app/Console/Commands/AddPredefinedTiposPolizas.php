<?php

namespace App\Console\Commands;

use App\Models\Empresa;
use Illuminate\Console\Attributes\Description;
use Illuminate\Console\Attributes\Signature;
use Illuminate\Console\Command;

#[Description('Agrega tipos de pólizas predefinidas a todas las empresas existentes')]
#[Signature('polizas:add-predefined')]
class AddPredefinedTiposPolizas extends Command
{
    /**
     * Execute the console command.
     *
     * @return int
     */
    public function handle()
    {
        $empresas = Empresa::all();

        if ($empresas->isEmpty()) {
            $this->info('No hay empresas registradas.');

            return Command::SUCCESS;
        }

        $count = 0;

        foreach ($empresas as $empresa) {
            $empresa->cargarTiposPolizasPredeterminados();
            $count++;
        }

        $this->info("Se han agregado tipos de pólizas predefinidas a {$count} empresas.");

        return Command::SUCCESS;
    }
}
