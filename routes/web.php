<?php

use App\Http\Controllers\AccesoController;
use App\Http\Controllers\Auth\AuthenticatedSessionController;
use App\Http\Controllers\Auth\RegisteredUserController;
use App\Http\Controllers\CuentaController;
use App\Http\Controllers\DashboardController;
use App\Http\Controllers\EmpresaController;
use App\Http\Controllers\PolizaController;
use App\Http\Controllers\ReporteController;
use App\Http\Controllers\TipoPolizaController;
use App\Http\Controllers\UsuarioController;
use Illuminate\Support\Facades\Route;

// Numeric ids only; anything else is a 404 without calling the accounting core.
Route::pattern('empresa', '[0-9]{1,18}');
Route::pattern('cuenta', '[0-9]{1,18}');
Route::pattern('tipoPoliza', '[0-9]{1,18}');
Route::pattern('poliza', '[0-9]{1,18}');
Route::pattern('usuario', '[0-9]{1,18}');

Route::redirect('/', '/dashboard');

Route::middleware('guest')->group(function () {
    Route::get('/login', [AuthenticatedSessionController::class, 'create'])->name('login');
    Route::post('/login', [AuthenticatedSessionController::class, 'store']);
    Route::get('/register', [RegisteredUserController::class, 'create'])->name('register');
    Route::post('/register', [RegisteredUserController::class, 'store'])->middleware('throttle:6,1');
});

// auth.session ends the other sessions of a user whose password changed; active, those of a deactivated one.
Route::middleware(['auth', 'auth.session', 'active'])->group(function () {
    Route::post('/logout', [AuthenticatedSessionController::class, 'destroy'])->name('logout');
    Route::get('/dashboard', DashboardController::class)->name('dashboard');

    Route::resource('usuarios', UsuarioController::class)->except('show', 'destroy')->middleware('can:users.manage');

    // Anyone can list their companies and create new ones, which they then own.
    Route::resource('empresas', EmpresaController::class)->except('show')
        ->middlewareFor(['edit', 'update', 'destroy'], 'can:company.manage,empresa');

    // Everything below belongs to one company and needs at least access to it (404 otherwise). The accounting core
    // also looks every record up within {empresa}.
    Route::prefix('empresas/{empresa}')->name('empresas.')->middleware('can:company.view,empresa')->group(function () {
        $changes = ['create', 'store', 'edit', 'update', 'destroy'];

        Route::resource('cuentas', CuentaController::class)->except('show')
            ->middlewareFor($changes, 'can:company.books,empresa');
        Route::resource('tipos-polizas', TipoPolizaController::class)
            ->parameters(['tipos-polizas' => 'tipoPoliza'])
            ->except('show')
            ->middlewareFor($changes, 'can:company.books,empresa');
        // Posted entries are corrected by editing, never deleted (audit trail).
        Route::resource('polizas', PolizaController::class)->except('destroy')
            ->middlewareFor(array_diff($changes, ['destroy']), 'can:company.books,empresa');

        Route::get('reportes', [ReporteController::class, 'index'])->name('reportes.index');
        Route::get('reportes/balanza', [ReporteController::class, 'balanza'])->name('reportes.balanza');
        Route::get('reportes/diario', [ReporteController::class, 'diario'])->name('reportes.diario');
        Route::get('reportes/balanza.pdf', [ReporteController::class, 'balanzaPdf'])->name('reportes.balanza.pdf');
        Route::get('reportes/diario.pdf', [ReporteController::class, 'diarioPdf'])->name('reportes.diario.pdf');

        Route::middleware('can:company.manage,empresa')->group(function () {
            Route::get('accesos', [AccesoController::class, 'index'])->name('accesos.index');
            Route::post('accesos', [AccesoController::class, 'store'])->name('accesos.store')->middleware('throttle:30,1');
            Route::put('accesos/{usuario}', [AccesoController::class, 'update'])->name('accesos.update');
            Route::delete('accesos/{usuario}', [AccesoController::class, 'destroy'])->name('accesos.destroy');
        });
    });
});
