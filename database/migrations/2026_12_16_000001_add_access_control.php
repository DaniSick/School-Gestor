<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        // Registration needs them, also on installations that never ran the demo seeders.
        DB::table('roles')->upsert([
            ['id' => 1, 'name' => 'Súper admin', 'created_at' => now(), 'updated_at' => now()],
            ['id' => 2, 'name' => 'Usuario', 'created_at' => now(), 'updated_at' => now()],
        ], ['id'], ['name', 'updated_at']);

        Schema::table('users', function (Blueprint $table) {
            $table->boolean('activo')->default(true);
        });

        Schema::create('empresa_usuario', function (Blueprint $table) {
            $table->id();
            // No foreign key: ledger-core owns `empresas` and may create it after these migrations run.
            $table->unsignedBigInteger('empresa_id');
            $table->foreignId('user_id')->constrained()->cascadeOnDelete();
            $table->string('rol', 20);
            $table->timestamps();

            $table->unique(['empresa_id', 'user_id']);
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('empresa_usuario');
        Schema::table('users', function (Blueprint $table) {
            $table->dropColumn('activo');
        });
    }
};
