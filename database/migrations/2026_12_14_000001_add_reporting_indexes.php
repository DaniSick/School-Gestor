<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;

/**
 * Indexes for the reports service and journal screens.
 * PostgreSQL does not index foreign keys automatically (MySQL/InnoDB does), so the single-column
 * FK indexes are only created where they are missing.
 */
return new class extends Migration
{
    public function up(): void
    {
        Schema::table('contenedores_polizas', function (Blueprint $table) {
            $table->index(['empresa_id', 'finalizado', 'fecha'], 'contenedores_polizas_reporting_idx');
        });

        if (DB::getDriverName() !== 'mysql') {
            Schema::table('lineas_polizas', function (Blueprint $table) {
                $table->index('contenedor_poliza_id');
                $table->index('cuenta_id');
            });
            Schema::table('cuentas', function (Blueprint $table) {
                $table->index('parent_id');
            });
        }
    }

    public function down(): void
    {
        Schema::table('contenedores_polizas', function (Blueprint $table) {
            $table->dropIndex('contenedores_polizas_reporting_idx');
        });

        if (DB::getDriverName() !== 'mysql') {
            Schema::table('lineas_polizas', function (Blueprint $table) {
                $table->dropIndex(['contenedor_poliza_id']);
                $table->dropIndex(['cuenta_id']);
            });
            Schema::table('cuentas', function (Blueprint $table) {
                $table->dropIndex(['parent_id']);
            });
        }
    }
};
