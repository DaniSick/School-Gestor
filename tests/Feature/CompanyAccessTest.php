<?php

namespace Tests\Feature;

use App\Access\CompanyRole;
use App\Models\Acceso;
use App\Models\User;
use Illuminate\Http\Client\Request;
use Illuminate\Routing\Route as RoutingRoute;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Facades\Route;
use Inertia\Testing\AssertableInertia as Assert;
use Tests\TestCase;

class CompanyAccessTest extends TestCase
{
    private array $form = [
        'nombre' => 'Acme', 'razon_social' => 'Acme S.A. de C.V.', 'rfc' => 'ACM010101AB1', 'direccion' => 'Calle 1', 'telefono' => '5550000000',
        'email' => 'acme@example.com', 'representante_legal' => 'Juan', 'fecha_creacion' => '2020-01-01', 'estatus' => true,
    ];

    /** Every route about one company, so a new one cannot be left unprotected. @return list<array{0: string, 1: string}> */
    private function companyRoutes(): array
    {
        $routes = array_filter(iterator_to_array(Route::getRoutes()), fn (RoutingRoute $r) => str_contains($r->uri(), '{empresa}'));
        $this->assertGreaterThan(25, count($routes));

        return array_values(array_map(fn (RoutingRoute $r) => [$r->methods()[0], '/'.preg_replace('/\{\w+\}/', '1', $r->uri())], $routes));
    }

    private function companyCalls(): int
    {
        return Http::recorded(fn (Request $r) => str_contains($r->url(), '/empresas/1'))->count();
    }

    public function test_a_company_without_access_looks_missing_on_every_route(): void
    {
        $this->signIn(null);

        foreach ($this->companyRoutes() as [$method, $uri]) {
            $this->assertSame(404, $this->call($method, $uri)->status(), "{$method} {$uri}");
        }
        $this->assertSame(0, $this->companyCalls());
    }

    public function test_access_to_one_company_does_not_open_another(): void
    {
        $this->grant($this->signIn(null), CompanyRole::Propietario, 2);

        foreach ($this->companyRoutes() as [$method, $uri]) {
            $this->assertSame(404, $this->call($method, $uri)->status(), "{$method} {$uri}");
        }
    }

    public function test_consulta_can_read_but_change_nothing(): void
    {
        $this->signIn(CompanyRole::Consulta);
        $this->ledger('GET', '/empresas/1/cuentas', []);

        $this->get('/empresas/1/cuentas')->assertOk();
        foreach ($this->companyRoutes() as [$method, $uri]) {
            if ($method !== 'GET' || preg_match('#/(create|edit|accesos)$#', $uri)) {
                $this->assertSame(403, $this->call($method, $uri)->status(), "{$method} {$uri}");
            }
        }
    }

    public function test_contador_keeps_the_books_but_does_not_manage_the_company(): void
    {
        $this->signIn(CompanyRole::Contador);
        $this->ledger('DELETE', '/empresas/1/cuentas/5', null, 204);

        $this->delete('/empresas/1/cuentas/5')->assertRedirect();
        $this->get('/empresas/1/edit')->assertForbidden();
        $this->put('/empresas/1')->assertForbidden();
        $this->delete('/empresas/1')->assertForbidden();
        $this->get('/empresas/1/accesos')->assertForbidden();
        $this->post('/empresas/1/accesos', ['email' => 'x@example.com', 'rol' => 'propietario'])->assertForbidden();
    }

    /** The gate of every company route, spelled out: changing one must be a decision. */
    public function test_each_company_route_asks_for_the_expected_permission(): void
    {
        $expected = fn (string $name) => match (true) {
            in_array($name, ['empresas.edit', 'empresas.update', 'empresas.destroy'], true), str_starts_with($name, 'empresas.accesos.') => 'company.manage',
            (bool) preg_match('/^empresas\.(cuentas|tipos-polizas|polizas)\.(create|store|edit|update|destroy)$/', $name) => 'company.books',
            default => 'company.view',
        };

        foreach (Route::getRoutes() as $route) {
            if (! str_contains($route->uri(), '{empresa}')) {
                continue;
            }
            $gates = array_values(array_filter($route->gatherMiddleware(), fn ($m) => str_starts_with($m, 'can:')));
            $this->assertSame('can:'.$expected($route->getName()).',empresa', end($gates), $route->getName());
        }
    }

    public function test_contador_posts_entries_and_consulta_reads_reports(): void
    {
        $this->signIn(CompanyRole::Contador);
        $this->ledgerError('POST', '/empresas/1/polizas', 400, 'validation_failed', 'Datos no válidos.', ['fecha' => ['Falta.']]);
        $entry = ['tipo_poliza_id' => 1, 'descripcion' => 'x', 'fecha' => '2026-01-01', 'lineas' => [
            ['cuenta_id' => 1, 'cargo' => '1', 'abono' => '0'], ['cuenta_id' => 2, 'cargo' => '0', 'abono' => '1'],
        ]];
        $this->post('/empresas/1/polizas', $entry)->assertSessionHasErrors('fecha'); // reached the core

        $this->signIn(CompanyRole::Consulta);
        $this->ledgerRaw('GET', '/empresas/1/diario.pdf', '%PDF');
        $this->get('/empresas/1/reportes')->assertOk();
        $this->get('/empresas/1/reportes/diario.pdf?desde=2026-01-01&hasta=2026-01-31')->assertOk();
    }

    public function test_listings_only_ask_for_the_companies_of_the_user(): void
    {
        $user = $this->signIn();
        $this->grant($user, CompanyRole::Consulta, 3);
        $this->ledger('GET', '/empresas/options', [['id' => 1, 'nombre' => 'Acme'], ['id' => 3, 'nombre' => 'Gamma']]);
        $this->ledger('GET', '/stats', ['empresas' => 2, 'cuentas' => 18, 'polizas' => 0]);

        $this->get('/dashboard')->assertInertia(fn (Assert $page) => $page
            ->where('stats.empresas', 2)
            ->where('empresasDisponibles', [
                ['id' => 1, 'nombre' => 'Acme', 'rol' => 'propietario'],
                ['id' => 3, 'nombre' => 'Gamma', 'rol' => 'consulta'],
            ]));

        Http::assertSent(fn (Request $r) => str_contains(urldecode($r->url()), '/stats?ids=1,3'));
        Http::assertSent(fn (Request $r) => str_contains(urldecode($r->url()), '/options?ids=1,3'));
    }

    public function test_a_new_user_sees_nothing_without_asking_the_core(): void
    {
        $this->signIn(null);

        $this->get('/empresas')->assertInertia(fn (Assert $page) => $page->where('empresas.data', [])->where('empresasDisponibles', []));
        $this->get('/dashboard')->assertInertia(fn (Assert $page) => $page->where('stats.empresas', 0));

        Http::assertNothingSent();
    }

    public function test_companies_of_others_are_dropped_even_if_an_older_core_ignores_the_filter(): void
    {
        $this->signIn();
        $other = ['id' => 2, 'nombre' => 'Ajena'] + $this->company;
        $this->ledger('GET', '/empresas/options', [['id' => 1, 'nombre' => 'Acme'], ['id' => 2, 'nombre' => 'Ajena']]);
        $this->ledger('GET', '/empresas', ['data' => [$this->company, $other], 'page' => 1, 'size' => 20, 'total' => 2, 'lastPage' => 1]);

        $this->get('/empresas')->assertInertia(fn (Assert $page) => $page->has('empresas.data', 1)->has('empresasDisponibles', 1));
    }

    public function test_the_creator_owns_the_new_company_and_deleting_it_removes_its_accesses(): void
    {
        $user = $this->signIn(null);
        $this->grant(User::factory()->create(), CompanyRole::Propietario); // left over from a company with the same id
        $this->ledger('POST', '/empresas', $this->company, 201);
        $this->ledger('DELETE', '/empresas/1', null, 204);

        $this->post('/empresas', $this->form)->assertRedirect(route('empresas.index'));
        $this->assertSame([[$user->id, CompanyRole::Propietario]], Acceso::all()->map(fn ($a) => [$a->user_id, $a->rol])->all());

        $this->delete('/empresas/1')->assertRedirect();
        $this->assertDatabaseCount('empresa_usuario', 0);
    }

    public function test_an_unconfirmed_creation_points_to_the_super_admin(): void
    {
        $this->signIn(null);
        $this->ledgerRaw('POST', '/empresas', null, 502);

        $this->post('/empresas', $this->form)
            ->assertSessionHas('error', fn (string $message) => str_contains($message, 'súper administrador'));
        $this->assertDatabaseCount('empresa_usuario', 0);
    }

    public function test_super_admin_reaches_every_company(): void
    {
        $this->signInSuperAdmin();
        $this->ledger('GET', '/empresas/1/cuentas', []);

        $this->get('/empresas/1/cuentas')->assertInertia(fn (Assert $page) => $page
            ->where('auth.user.superAdmin', true)->where('empresasDisponibles.0.rol', 'propietario'));
        $this->get('/empresas/1/accesos')->assertOk();
        Http::assertNotSent(fn (Request $r) => str_contains($r->url(), 'ids='));
    }

    public function test_owner_grants_changes_and_revokes_access(): void
    {
        $this->signIn();
        $ana = User::factory()->create(['email' => 'ana@example.com']);

        $this->post('/empresas/1/accesos', ['email' => 'Ana@example.com', 'rol' => 'consulta'])->assertSessionHas('success');
        $this->get('/empresas/1/accesos')->assertInertia(fn (Assert $page) => $page->component('Accesos/Index')->has('accesos', 2));
        $this->put("/empresas/1/accesos/{$ana->id}", ['rol' => 'contador'])->assertSessionHas('success');
        $this->assertDatabaseHas('empresa_usuario', ['user_id' => $ana->id, 'rol' => 'contador']);
        $this->delete("/empresas/1/accesos/{$ana->id}")->assertSessionHas('success');
        $this->assertDatabaseMissing('empresa_usuario', ['user_id' => $ana->id]);
    }

    public function test_grants_are_validated(): void
    {
        $user = $this->signIn();
        User::factory()->create(['email' => 'off@example.com', 'activo' => false]);

        $this->post('/empresas/1/accesos', ['email' => 'nobody@example.com', 'rol' => 'consulta'])->assertSessionHasErrors('email');
        $this->post('/empresas/1/accesos', ['email' => 'off@example.com', 'rol' => 'consulta'])->assertSessionHasErrors('email');
        $this->post('/empresas/1/accesos', ['email' => $user->email, 'rol' => 'consulta'])->assertSessionHasErrors('email');
        $this->post('/empresas/1/accesos', ['email' => $user->email, 'rol' => 'dios'])->assertSessionHasErrors('rol');
        $this->assertDatabaseHas('empresa_usuario', ['user_id' => $user->id, 'rol' => 'propietario']);
    }

    public function test_the_last_owner_stays(): void
    {
        $user = $this->signIn();

        $this->put("/empresas/1/accesos/{$user->id}", ['rol' => 'consulta'])->assertSessionHas('error');
        $this->delete("/empresas/1/accesos/{$user->id}")->assertSessionHas('error');
        $this->assertDatabaseHas('empresa_usuario', ['user_id' => $user->id, 'rol' => 'propietario']);

        $this->grant($other = User::factory()->create(['activo' => false]), CompanyRole::Propietario);
        $this->delete("/empresas/1/accesos/{$user->id}")->assertSessionHas('error'); // a deactivated owner does not count
        $other->forceFill(['activo' => true])->save();
        $this->delete("/empresas/1/accesos/{$user->id}")->assertRedirect(route('empresas.index'));
        $this->get('/empresas/1/accesos')->assertNotFound();
    }

    public function test_owner_cannot_touch_the_accesses_of_another_company(): void
    {
        $this->signIn();
        $other = User::factory()->create();
        $this->grant($other, CompanyRole::Consulta, 2);

        $this->put("/empresas/1/accesos/{$other->id}", ['rol' => 'contador'])->assertNotFound();
        $this->delete("/empresas/1/accesos/{$other->id}")->assertNotFound();
        $this->assertDatabaseHas('empresa_usuario', ['empresa_id' => 2, 'user_id' => $other->id, 'rol' => 'consulta']);
    }
}
