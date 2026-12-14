<?php

namespace App\Console\Commands;

use Illuminate\Console\Attributes\Description;
use Illuminate\Console\Attributes\Signature;
use Illuminate\Console\Command;
use Illuminate\Support\Facades\Schema;

#[Description('Check if a table exists in the database')]
#[Signature('db:check-table {table}')]
class CheckTableCommand extends Command
{
    /**
     * Execute the console command.
     */
    public function handle()
    {
        $table = $this->argument('table');

        if (Schema::hasTable($table)) {
            $this->info("The table '{$table}' exists in the database.");
        } else {
            $this->error("The table '{$table}' does not exist in the database.");
        }
    }
}
