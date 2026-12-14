<?php

use App\Livewire\Auth\LoginForm;
use App\Livewire\Auth\RegisterForm;
use App\Livewire\ContenedoresPolizasView;
use App\Livewire\ContenedorPolizaCreate;
use App\Livewire\ContenedorPolizaDetails;
use App\Livewire\ContenedorPolizaEdit;
use App\Livewire\CuentaCreate;
use App\Livewire\CuentaEdit;
use App\Livewire\CuentasView;
use App\Livewire\EmpresaCreate;
use App\Livewire\EmpresaEdit;
use App\Livewire\EmpresaView;
use App\Livewire\PolizasView;
use App\Livewire\ReporteBalanza;
use App\Livewire\ReporteDiario;
use App\Livewire\ReportesView;
use App\Livewire\TipoPolizaCreate;
use App\Livewire\TipoPolizaEdit;
use App\Livewire\TiposPolizasView;
use Illuminate\Support\Facades\Auth;
use Illuminate\Support\Facades\Route;
use Illuminate\Support\Facades\Schema;

Route::get('/', function () {
    return Auth::check() ? redirect()->route('dashboard') : redirect()->route('login');
});

Route::middleware('guest')->group(function () {
    Route::get('/login', LoginForm::class)->name('login');
    Route::get('/register', RegisterForm::class)->name('register');
});

Route::middleware('auth')->group(function () {
    // Dashboard
    Route::get('/dashboard', function () {
        return view('dashboard');
    })->name('dashboard');

    Route::post('/logout', function () {
        Auth::logout();

        return redirect()->route('login');
    })->name('logout');

    // Rutas de Empresas
    Route::get('/empresas', EmpresaView::class)->name('empresas.view');
    Route::get('/empresas/create', EmpresaCreate::class)->name('empresas.create');
    Route::get('/empresas/edit/{id}', EmpresaEdit::class)->name('empresas.edit');

    // Rutas de Cuentas
    Route::get('/cuentas/create/{empresa_id}', CuentaCreate::class)->name('cuentas.create');
    Route::get('/cuentas/edit/{id}', CuentaEdit::class)->name('cuentas.edit');
    Route::get('/cuentas/{empresa_id}', CuentasView::class)->name('cuentas.view');

    // Rutas de Tipos de Pólizas
    Route::get('/tipos-polizas/create/{empresa_id}', TipoPolizaCreate::class)->name('tipos-polizas.create');
    Route::get('/tipos-polizas/edit/{id}', TipoPolizaEdit::class)->name('tipos-polizas.edit');
    Route::get('/tipos-polizas/{empresa_id}', TiposPolizasView::class)->name('tipos-polizas.view');

    // Rutas de Contenedores de Pólizas
    Route::get('/contenedores-polizas/{empresa_id}', ContenedoresPolizasView::class)->name('contenedores-polizas.view');
    Route::get('/contenedores-polizas/create/{empresa_id}', ContenedorPolizaCreate::class)->name('contenedores-polizas.create');
    Route::get('/contenedores-polizas/edit/{id}', ContenedorPolizaEdit::class)->name('contenedores-polizas.edit');
    Route::get('/contenedores-polizas/details/{id}', ContenedorPolizaDetails::class)->name('contenedores-polizas.view-details');

    // Rutas de Pólizas (original)
    Route::get('/polizas/{empresa_id}/{cuenta_id}', PolizasView::class)->name('polizas.view');

    // Rutas de Reportes
    Route::get('/reportes/{empresa_id?}', ReportesView::class)->name('reportes.view');
    Route::get('/reportes/balanza/{empresa_id}/{fecha_inicio}/{fecha_fin}/{mostrar_sin_movimientos?}', ReporteBalanza::class)->name('reportes.balanza');
    Route::get('/reportes/diario/{empresa_id}/{fecha_inicio}/{fecha_fin}', ReporteDiario::class)->name('reportes.diario');
});

// Ruta para verificar tabla (utilidad de desarrollo)
Route::get('/check-table', function () {
    if (Schema::hasTable('tipos_polizas')) {
        return 'La tabla tipos_polizas existe.';
    } else {
        return 'La tabla tipos_polizas no existe.';
    }
});
