<?php

use App\Http\Controllers\Auth\AuthenticatedSessionController;
use App\Http\Controllers\Auth\RegisteredUserController;
use App\Http\Controllers\CuentaController;
use App\Http\Controllers\DashboardController;
use App\Http\Controllers\EmpresaController;
use App\Http\Controllers\PolizaController;
use App\Http\Controllers\ReporteController;
use App\Http\Controllers\TipoPolizaController;
use Illuminate\Support\Facades\Route;

// Numeric ids only: avoids database errors (PostgreSQL rejects non-numeric bigint input) and gives 404s.
Route::pattern('empresa', '[0-9]+');
Route::pattern('cuenta', '[0-9]+');
Route::pattern('tipoPoliza', '[0-9]+');
Route::pattern('poliza', '[0-9]+');

Route::redirect('/', '/dashboard');

Route::middleware('guest')->group(function () {
    Route::get('/login', [AuthenticatedSessionController::class, 'create'])->name('login');
    Route::post('/login', [AuthenticatedSessionController::class, 'store']);
    Route::get('/register', [RegisteredUserController::class, 'create'])->name('register');
    Route::post('/register', [RegisteredUserController::class, 'store'])->middleware('throttle:6,1');
});

Route::middleware('auth')->group(function () {
    Route::post('/logout', [AuthenticatedSessionController::class, 'destroy'])->name('logout');
    Route::get('/dashboard', DashboardController::class)->name('dashboard');

    Route::resource('empresas', EmpresaController::class)->except('show');

    // Everything below belongs to one company. scopeBindings() guarantees that a child
    // model in the URL (cuenta, tipo de póliza, póliza) belongs to {empresa}, otherwise 404.
    Route::prefix('empresas/{empresa}')->name('empresas.')->scopeBindings()->group(function () {
        Route::resource('cuentas', CuentaController::class)->except('show');
        Route::resource('tipos-polizas', TipoPolizaController::class)
            ->parameters(['tipos-polizas' => 'tipoPoliza'])
            ->except('show');
        // Posted entries are corrected by editing, never deleted (audit trail).
        Route::resource('polizas', PolizaController::class)->except('destroy');

        Route::get('reportes', [ReporteController::class, 'index'])->name('reportes.index');
        Route::get('reportes/balanza', [ReporteController::class, 'balanza'])->name('reportes.balanza');
        Route::get('reportes/diario', [ReporteController::class, 'diario'])->name('reportes.diario');
        Route::get('reportes/{reporte}.pdf', [ReporteController::class, 'pdf'])
            ->whereIn('reporte', ['balanza', 'diario'])
            ->name('reportes.pdf');
    });
});
