<?php

namespace App\Http\Controllers;

use App\Models\ContenedorPoliza;
use App\Models\Cuenta;
use App\Models\Empresa;
use Inertia\Inertia;
use Inertia\Response;

class DashboardController extends Controller
{
    public function __invoke(): Response
    {
        return Inertia::render('Dashboard', [
            'stats' => [
                'empresas' => Empresa::count(),
                'cuentas' => Cuenta::count(),
                'polizas' => ContenedorPoliza::count(),
            ],
        ]);
    }
}
