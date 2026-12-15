<?php

namespace Database\Seeders;

use Illuminate\Database\Seeder;

class DatabaseSeeder extends Seeder
{
    /**
     * Seed the application's database.
     */
    public function run(): void
    {
        $this->call([
            // First and repeatable: it needs the accounting core, so if that is not ready nothing else was inserted.
            EmpresaSeeder::class,
            RoleSeeder::class,
            UserSeeder::class,
            MenuSeeder::class,  // Asegurarse de que se incluya MenuSeeder
        ]);
    }
}
