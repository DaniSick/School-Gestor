<?php

namespace Tests\Feature;

use Database\Seeders\EmpresaSeeder;
use Inertia\Testing\AssertableInertia as Assert;
use Tests\TestCase;

class EmpresaTest extends TestCase
{
    private array $form = [
        'nombre' => 'Acme', 'razon_social' => 'Acme S.A. de C.V.', 'rfc' => 'ACM010101AB1', 'direccion' => 'Calle 1', 'telefono' => '5550000000',
        'email' => 'acme@example.com', 'representante_legal' => 'Juan', 'fecha_creacion' => '2020-01-01', 'estatus' => true,
    ];

    public function test_index_shows_a_page_of_companies_next_to_the_switcher_list(): void
    {
        $this->signIn();
        $this->ledger('GET', '/empresas', ['data' => [$this->company], 'page' => 2, 'size' => 20, 'total' => 21, 'lastPage' => 2]);

        $this->get(route('empresas.index', ['page' => 2]))->assertInertia(fn (Assert $page) => $page
            ->component('Empresas/Index')
            ->where('empresas.page', 2)
            ->where('empresas.data.0.razonSocial', 'Acme S.A. de C.V.')
            // Regression: the switcher list must survive next to the paginated page prop.
            ->where('empresasDisponibles', [['id' => 1, 'nombre' => 'Acme', 'rol' => 'propietario']]));
    }

    public function test_store_forwards_only_known_fields(): void
    {
        $this->signIn();
        $this->ledger('POST', '/empresas', $this->company, 201);

        $this->post(route('empresas.store'), $this->form + ['id' => 99, 'admin' => true])
            ->assertRedirect(route('empresas.index'))->assertSessionHas('success');

        $this->assertLedgerReceived('POST', '/empresas', $this->form);
    }

    public function test_validation_errors_of_the_core_reach_the_form_fields(): void
    {
        $this->signIn();
        $this->ledgerError('POST', '/empresas', 400, 'validation_failed', 'Los datos no son válidos.', ['rfc' => ['El RFC ya está registrado.']]);

        $this->from(route('empresas.create'))->post(route('empresas.store'), $this->form)
            ->assertRedirect(route('empresas.create'))
            ->assertSessionHasErrors(['rfc' => 'El RFC ya está registrado.']);
    }

    public function test_edit_update_and_delete(): void
    {
        $this->signIn();
        $this->ledger('PUT', '/empresas/1', $this->company);
        $this->ledger('DELETE', '/empresas/1', null, 204);

        $this->get(route('empresas.edit', 1))->assertInertia(fn (Assert $page) => $page->where('empresa.rfc', 'ACM010101AB1'));
        $this->put(route('empresas.update', 1), $this->form)->assertRedirect(route('empresas.index'));
        $this->delete(route('empresas.destroy', 1))->assertRedirect(route('empresas.index'));

        $this->assertLedgerReceived('DELETE', '/empresas/1');
    }

    public function test_unknown_or_malformed_ids_are_not_found(): void
    {
        $this->signInSuperAdmin();
        $this->ledgerError('GET', '/empresas/7', 404, 'not_found', 'Empresa no encontrada.');

        $this->get(route('empresas.edit', 7))->assertNotFound();
        $this->get('/empresas/abc/edit')->assertNotFound();
        $this->get('/empresas/99999999999999999999/edit')->assertNotFound();
    }

    public function test_guests_never_reach_the_core(): void
    {
        $this->get(route('empresas.index'))->assertRedirect(route('login'));
        $this->delete(route('empresas.destroy', 1))->assertRedirect(route('login'));

        $this->assertSame(0, $this->ledgerCalls('DELETE', '/empresas/1'));
    }

    public function test_recalculate_command_covers_one_or_every_company(): void
    {
        $this->ledger('POST', '/empresas/1/balances/recalculate', null, 204);
        $this->ledger('POST', '/empresas/2/balances/recalculate', null, 204);
        $this->ledger('GET', '/empresas/options', [['id' => 1, 'nombre' => 'Acme'], ['id' => 2, 'nombre' => 'Beta']]);

        $this->artisan('ledger:recalculate-balances')->assertSuccessful();
        $this->artisan('ledger:recalculate-balances', ['empresa' => 2])->assertSuccessful();

        $this->assertSame(1, $this->ledgerCalls('POST', '/empresas/1/balances/recalculate'));
        $this->assertSame(2, $this->ledgerCalls('POST', '/empresas/2/balances/recalculate'));
    }

    public function test_recalculate_command_continues_after_a_failure_and_reports_it(): void
    {
        $this->ledger('GET', '/empresas/options', [['id' => 9, 'nombre' => 'Gone'], ['id' => 1, 'nombre' => 'Acme']]);
        $this->ledgerError('POST', '/empresas/9/balances/recalculate', 404, 'not_found', 'Empresa no encontrada.');
        $this->ledger('POST', '/empresas/1/balances/recalculate', null, 204);

        $this->artisan('ledger:recalculate-balances')
            ->expectsOutputToContain('Company 9: Empresa no encontrada.')
            ->expectsOutputToContain('1 of 2 company(ies) recalculated.')
            ->assertFailed();
    }

    public function test_demo_companies_are_seeded_once_through_the_core(): void
    {
        $this->ledger('GET', '/empresas/options', [['id' => 1, 'nombre' => 'Empresa Ejemplo S.A. de C.V.']]);
        $this->ledger('POST', '/empresas', $this->company, 201);

        $this->seed(EmpresaSeeder::class);

        $this->assertSame(1, $this->ledgerCalls('POST', '/empresas'));
    }
}
