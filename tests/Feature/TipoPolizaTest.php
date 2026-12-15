<?php

namespace Tests\Feature;

use Inertia\Testing\AssertableInertia as Assert;
use Tests\TestCase;

class TipoPolizaTest extends TestCase
{
    private array $diario = ['id' => 3, 'tipo' => 'Dr', 'descripcion' => 'Diario'];

    public function test_crud_goes_through_the_core(): void
    {
        $this->signIn();
        $this->ledger('GET', '/empresas/1/tipos-polizas', [$this->diario]);
        $this->ledger('GET', '/empresas/1/tipos-polizas/3', $this->diario);
        $this->ledger('POST', '/empresas/1/tipos-polizas', $this->diario, 201);
        $this->ledger('PUT', '/empresas/1/tipos-polizas/3', $this->diario);
        $this->ledger('DELETE', '/empresas/1/tipos-polizas/3', null, 204);
        $form = ['tipo' => 'Dr', 'descripcion' => 'Diario'];
        $index = route('empresas.tipos-polizas.index', 1);

        $this->get($index)->assertInertia(fn (Assert $page) => $page->component('TiposPolizas/Index')->where('tipos', [$this->diario]));
        $this->get(route('empresas.tipos-polizas.create', 1))->assertInertia(fn (Assert $page) => $page->component('TiposPolizas/Form'));
        $this->get(route('empresas.tipos-polizas.edit', [1, 3]))->assertInertia(fn (Assert $page) => $page->where('tipo', $this->diario));
        $this->post(route('empresas.tipos-polizas.store', 1), $form)->assertRedirect($index);
        $this->put(route('empresas.tipos-polizas.update', [1, 3]), $form)->assertRedirect($index);
        $this->delete(route('empresas.tipos-polizas.destroy', [1, 3]))->assertRedirect($index);

        $this->assertLedgerReceived('POST', '/empresas/1/tipos-polizas', $form);
        $this->assertLedgerReceived('PUT', '/empresas/1/tipos-polizas/3', $form);
    }
}
