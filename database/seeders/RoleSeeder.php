<?php

namespace Database\Seeders;

use App\Access\SystemRole;
use Illuminate\Database\Seeder;
use Illuminate\Support\Facades\DB;

class RoleSeeder extends Seeder
{
    /** Repeatable: the migrations already create these rows. */
    public function run(): void
    {
        DB::table('roles')->upsert([
            ['id' => SystemRole::SuperAdmin->value, 'name' => 'Súper admin', 'created_at' => now(), 'updated_at' => now()],
            ['id' => SystemRole::User->value, 'name' => 'Usuario', 'created_at' => now(), 'updated_at' => now()],
        ], ['id'], ['name', 'updated_at']);
    }
}
