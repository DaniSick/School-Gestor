<?php

namespace App\Http\Controllers;

use App\Access\CompanyAccess;
use App\Ledger\Contracts\Companies;
use Illuminate\Http\Request;
use Inertia\Inertia;
use Inertia\Response;

class DashboardController extends Controller
{
    public function __invoke(Request $request, Companies $companies, CompanyAccess $access): Response
    {
        return Inertia::render('Dashboard', ['stats' => $companies->stats($access->scope($request->user()))]);
    }
}
