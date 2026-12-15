<?php

namespace App\Http\Controllers;

use App\Ledger\Contracts\Companies;
use Inertia\Inertia;
use Inertia\Response;

class DashboardController extends Controller
{
    public function __invoke(Companies $companies): Response
    {
        return Inertia::render('Dashboard', ['stats' => $companies->stats()]);
    }
}
