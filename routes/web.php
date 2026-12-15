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

// Numeric ids only; anything else is a 404 without calling the accounting core.
Route::pattern('empresa', '[0-9]{1,18}');
Route::pattern('cuenta', '[0-9]{1,18}');
Route::pattern('tipoPoliza', '[0-9]{1,18}');
Route::pattern('poliza', '[0-9]{1,18}');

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

    // Everything below belongs to one company. The accounting core looks every record up within
    // {empresa} and answers 404 when it belongs to another one.
    Route::prefix('empresas/{empresa}')->name('empresas.')->group(function () {
        Route::resource('cuentas', CuentaController::class)->except('show');
        Route::resource('tipos-polizas', TipoPolizaController::class)
            ->parameters(['tipos-polizas' => 'tipoPoliza'])
            ->except('show');
        // Posted entries are corrected by editing, never deleted (audit trail).
        Route::resource('polizas', PolizaController::class)->except('destroy');

        Route::get('reportes', [ReporteController::class, 'index'])->name('reportes.index');
        Route::get('reportes/balanza', [ReporteController::class, 'balanza'])->name('reportes.balanza');
        Route::get('reportes/diario', [ReporteController::class, 'diario'])->name('reportes.diario');
        Route::get('reportes/balanza.pdf', [ReporteController::class, 'balanzaPdf'])->name('reportes.balanza.pdf');
        Route::get('reportes/diario.pdf', [ReporteController::class, 'diarioPdf'])->name('reportes.diario.pdf');
    });
});
