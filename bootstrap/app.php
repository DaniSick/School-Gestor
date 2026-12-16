<?php

use App\Http\Middleware\EnsureUserIsActive;
use App\Http\Middleware\HandleInertiaRequests;
use App\Ledger\Exceptions\LedgerException;
use App\Ledger\Exceptions\LedgerNotFound;
use App\Ledger\Exceptions\LedgerRejected;
use App\Ledger\Exceptions\LedgerUnavailable;
use App\Ledger\Exceptions\LedgerValidationFailed;
use Illuminate\Foundation\Application;
use Illuminate\Foundation\Configuration\Exceptions;
use Illuminate\Foundation\Configuration\Middleware;
use Illuminate\Http\Middleware\AddLinkHeadersForPreloadedAssets;
use Illuminate\Http\Request;
use Illuminate\Validation\ValidationException;
use Inertia\Inertia;
use Symfony\Component\HttpKernel\Exception\NotFoundHttpException;

return Application::configure(basePath: dirname(__DIR__))
    ->withRouting(
        web: __DIR__.'/../routes/web.php',
        commands: __DIR__.'/../routes/console.php',
        health: '/up',
    )
    ->withMiddleware(function (Middleware $middleware): void {
        $middleware->web(append: [
            HandleInertiaRequests::class,
            AddLinkHeadersForPreloadedAssets::class,
        ]);
        $middleware->alias(['active' => EnsureUserIsActive::class]);
        // Behind the Docker reverse proxy / Swarm ingress.
        $middleware->trustProxies(at: '*');
    })
    ->withExceptions(function (Exceptions $exceptions): void {
        // Accounting failures, translated once for every controller.
        $exceptions->map(LedgerValidationFailed::class, fn (LedgerValidationFailed $e) => ValidationException::withMessages($e->fields));
        $exceptions->map(LedgerNotFound::class, fn (LedgerNotFound $e) => new NotFoundHttpException($e->getMessage(), $e));
        $exceptions->dontReport(LedgerRejected::class);

        $exceptions->render(function (LedgerException $e, Request $request) {
            // Keep the user on the form they submitted; a page that cannot load shows an error screen.
            if (! $request->isMethodSafe()) {
                return back()->with('error', $e->getMessage());
            }

            return Inertia::render('Errors/Ledger', [
                'message' => $e->getMessage(),
                // Overrides the shared list: asking a hanging core again would double the wait.
                'empresasDisponibles' => [],
            ])
                ->toResponse($request)
                ->setStatusCode($e instanceof LedgerUnavailable ? 503 : 400);
        });
    })->create();
