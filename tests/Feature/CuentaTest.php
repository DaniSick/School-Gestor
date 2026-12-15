<?php

namespace Tests\Feature;

use Inertia\Testing\AssertableInertia as Assert;
use Tests\TestCase;

class CuentaTest extends TestCase
{
    private array $caja = ['id' => 2, 'parentId' => 1, 'numero' => '1101', 'nombre' => 'Caja', 'tipo' => 'detalle', 'cargo' => '10.00', 'haber' => '0.00'];

    private array $form = ['numero' => '1101', 'nombre' => 'Caja', 'tipo' => 'detalle', 'parent_id' => 1];

    protected function setUp(): void
    {
        parent::setUp();
        $this->signIn();
        $this->ledger('GET', '/empresas/1/cuentas', [$this->caja]);
        $this->ledger('GET', '/empresas/1/cuentas/2', $this->caja);
        $this->ledger('GET', '/empresas/1/cuentas/options', [['id' => 1, 'numero' => '1100', 'nombre' => 'Efectivo']]);
    }

    public function test_pages_receive_the_chart_and_the_possible_parents(): void
    {
        $this->get(route('empresas.cuentas.index', 1))->assertInertia(fn (Assert $page) => $page
            ->component('Cuentas/Index')->where('empresa.nombre', 'Acme')->where('cuentas.0.numero', '1101'));
        $this->get(route('empresas.cuentas.create', 1))->assertInertia(fn (Assert $page) => $page
            ->component('Cuentas/Form')->has('padres', 1)->missing('cuenta'));
        $this->get(route('empresas.cuentas.edit', [1, 2]))->assertInertia(fn (Assert $page) => $page
            ->where('cuenta.parentId', 1)->has('padres', 1));
    }

    public function test_create_and_update_forward_the_form(): void
    {
        $this->ledger('POST', '/empresas/1/cuentas', $this->caja, 201);
        $this->ledger('PUT', '/empresas/1/cuentas/2', $this->caja);

        $this->post(route('empresas.cuentas.store', 1), $this->form + ['cargo' => '999'])->assertRedirect(route('empresas.cuentas.index', 1));
        $this->put(route('empresas.cuentas.update', [1, 2]), [...$this->form, 'parent_id' => null])->assertRedirect(route('empresas.cuentas.index', 1));

        $this->assertLedgerReceived('POST', '/empresas/1/cuentas', $this->form);
        // An explicit null moves the account to the root; leaving it out would keep the current parent.
        $this->assertLedgerReceived('PUT', '/empresas/1/cuentas/2', [...$this->form, 'parent_id' => null]);
    }

    public function test_a_refused_deletion_keeps_the_user_on_the_page_with_the_reason(): void
    {
        $reason = 'No se puede eliminar: la cuenta o sus subcuentas tienen movimientos.';
        $this->ledgerError('DELETE', '/empresas/1/cuentas/2', 409, 'conflict', $reason);

        $this->from(route('empresas.cuentas.index', 1))->delete(route('empresas.cuentas.destroy', [1, 2]))
            ->assertRedirect(route('empresas.cuentas.index', 1))
            ->assertSessionHas('error', $reason);
    }

    public function test_deletes_an_unused_account(): void
    {
        $this->ledger('DELETE', '/empresas/1/cuentas/2', null, 204);

        $this->delete(route('empresas.cuentas.destroy', [1, 2]))->assertSessionHas('success');
    }
}
