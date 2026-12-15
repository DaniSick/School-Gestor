<?php

namespace Tests\Feature;

use App\Models\User;
use Illuminate\Http\Client\Factory;
use Illuminate\Support\Facades\Http;
use Inertia\Testing\AssertableInertia as Assert;
use PHPUnit\Framework\Attributes\DataProvider;
use Tests\TestCase;

/** The web app must stay usable and explain itself when the accounting core fails. */
class LedgerOutageTest extends TestCase
{
    #[DataProvider('unusableAnswers')]
    public function test_pages_show_the_outage_screen_inside_the_app_shell(?string $body, int $status, int $attempts): void
    {
        $user = $this->signIn();
        $this->ledgerRaw('GET', '/stats', $body, $status);
        $this->ledgerRaw('GET', '/empresas/options', $body, $status);

        $this->get(route('dashboard'))->assertStatus(503)->assertInertia(fn (Assert $page) => $page
            ->component('Errors/Ledger')
            ->where('auth.user.id', $user->id)
            ->where('empresasDisponibles', []));

        $this->assertSame($attempts, $this->ledgerCalls('GET', '/stats'));
        $this->assertSame(0, $this->ledgerCalls('GET', '/empresas/options'), 'the outage screen must not wait for the core again');
    }

    public static function unusableAnswers(): array
    {
        return [
            'server error, retried once' => ['down', 503, 2],
            'rejected token, not retried' => ['{"error":"unauthorized","message":"Token inválido"}', 401, 1],
            'proxy page instead of JSON' => ['<html>hi</html>', 200, 1],
        ];
    }

    public function test_connection_failures_and_missing_configuration_are_outages(): void
    {
        $this->signIn();
        config(['services.ledger_core.token' => '']);
        $this->get(route('dashboard'))->assertStatus(503);

        config(['services.ledger_core.token' => 'test-token']);
        Http::swap(new Factory);
        Http::fake(fn () => Http::failedConnection());
        $this->get(route('dashboard'))->assertStatus(503);
    }

    public function test_signing_in_and_out_does_not_need_the_core(): void
    {
        $this->ledgerRaw('GET', '/empresas/options', 'down', 503);
        $user = User::factory()->create();

        $this->get(route('login'))->assertOk();
        $this->post(route('login'), ['email' => $user->email, 'password' => 'password'])->assertRedirect(route('dashboard'));
        $this->post(route('logout'))->assertRedirect(route('login'));
    }
}
