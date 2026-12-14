<?php

namespace Tests\Feature;

use App\Models\Empresa;
use App\Services\PolizaService;
use Tests\TestCase;

class CuentaTest extends TestCase
{
    public function test_account_number_is_unique_per_company_not_globally(): void
    {
        $this->signIn();
        $a = $this->empresaConCatalogo();
        $b = Empresa::factory()->create();

        // 1101 exists in company A; it must still be allowed in company B.
        $this->post(route('empresas.cuentas.store', $b), ['numero' => '1101', 'nombre' => 'Caja', 'tipo' => 'detalle'])
            ->assertSessionHasNoErrors();
        $this->post(route('empresas.cuentas.store', $a), ['numero' => '1101', 'nombre' => 'Caja', 'tipo' => 'detalle'])
            ->assertSessionHasErrors('numero');
    }

    public function test_parent_must_belong_to_the_same_company_and_be_a_summary_account(): void
    {
        $this->signIn();
        $a = $this->empresaConCatalogo();
        $b = $this->empresaConCatalogo();
        $padreDeB = $b->cuentas()->where('numero', '1100')->first();
        $detalleDeA = $a->cuentas()->where('numero', '1101')->first();

        $this->post(route('empresas.cuentas.store', $a), ['numero' => '9', 'nombre' => 'X', 'tipo' => 'detalle', 'parent_id' => $padreDeB->id])
            ->assertSessionHasErrors('parent_id');
        $this->post(route('empresas.cuentas.store', $a), ['numero' => '9', 'nombre' => 'X', 'tipo' => 'detalle', 'parent_id' => $detalleDeA->id])
            ->assertSessionHasErrors('parent_id');
    }

    public function test_account_cannot_become_its_own_descendant(): void
    {
        $this->signIn();
        $empresa = $this->empresaConCatalogo();
        $padre = $empresa->cuentas()->where('numero', '1100')->first();
        $hija = $empresa->cuentas()->create(['numero' => '1150', 'nombre' => 'Sub', 'tipo' => 'acumulativa', 'parent_id' => $padre->id]);

        $this->put(route('empresas.cuentas.update', [$empresa, $padre]), [
            'numero' => '1100', 'nombre' => $padre->nombre, 'tipo' => 'acumulativa', 'parent_id' => $hija->id,
        ])->assertSessionHasErrors('parent_id');
    }

    public function test_nested_urls_reject_accounts_of_another_company(): void
    {
        $this->signIn();
        $a = $this->empresaConCatalogo();
        $b = $this->empresaConCatalogo();
        $cuentaDeB = $b->cuentas()->first();

        $this->get(route('empresas.cuentas.edit', [$a, $cuentaDeB]))->assertNotFound();
        $this->delete(route('empresas.cuentas.destroy', [$a, $cuentaDeB]))->assertNotFound();
        $this->assertModelExists($cuentaDeB);
    }

    public function test_accounts_with_movements_cannot_be_deleted(): void
    {
        $this->signIn();
        $empresa = $this->empresaConCatalogo();
        $caja = $empresa->cuentas()->where('numero', '1101')->first();
        $bancos = $empresa->cuentas()->where('numero', '1102')->first();
        app(PolizaService::class)->create($empresa, [
            'tipo_poliza_id' => $empresa->tipoPolizas()->first()->id, 'descripcion' => 'x', 'fecha' => '2026-01-01',
            'lineas' => [
                ['cuenta_id' => $caja->id, 'cargo' => '10', 'abono' => '0'],
                ['cuenta_id' => $bancos->id, 'cargo' => '0', 'abono' => '10'],
            ],
        ]);

        // Neither the account nor its parent (which would cascade) can be removed.
        $this->delete(route('empresas.cuentas.destroy', [$empresa, $caja]))->assertSessionHas('error');
        $this->delete(route('empresas.cuentas.destroy', [$empresa, $caja->parent]))->assertSessionHas('error');
        $this->assertModelExists($caja);
    }

    public function test_unused_account_can_be_deleted(): void
    {
        $this->signIn();
        $empresa = $this->empresaConCatalogo();
        $cuenta = $empresa->cuentas()->where('numero', '1301')->first();

        $this->delete(route('empresas.cuentas.destroy', [$empresa, $cuenta]))->assertSessionHas('success');
        $this->assertModelMissing($cuenta);
    }

    private function postEntry(Empresa $empresa, string $debe, string $haber, string $monto): void
    {
        app(PolizaService::class)->create($empresa, [
            'tipo_poliza_id' => $empresa->tipoPolizas()->first()->id, 'descripcion' => 'x', 'fecha' => '2026-01-01',
            'lineas' => [
                ['cuenta_id' => $empresa->cuentas()->where('numero', $debe)->value('id'), 'cargo' => $monto, 'abono' => '0'],
                ['cuenta_id' => $empresa->cuentas()->where('numero', $haber)->value('id'), 'cargo' => '0', 'abono' => $monto],
            ],
        ]);
    }

    public function test_reparenting_an_account_moves_its_balance_between_ancestors(): void
    {
        $this->signIn();
        $empresa = $this->empresaConCatalogo();
        $this->postEntry($empresa, '1102', '1301', '250');
        $bancos = $empresa->cuentas()->where('numero', '1102')->first();
        $cxc = $empresa->cuentas()->where('numero', '1200')->first();

        $this->put(route('empresas.cuentas.update', [$empresa, $bancos]), [
            'numero' => '1102', 'nombre' => 'Bancos', 'tipo' => 'detalle', 'parent_id' => $cxc->id,
        ])->assertSessionHasNoErrors();

        $this->assertSame('0.00', $empresa->cuentas()->where('numero', '1100')->value('cargo'));
        $this->assertSame('250.00', $empresa->cuentas()->where('numero', '1200')->value('cargo'));
        $this->assertSame('250.00', $empresa->cuentas()->where('numero', '1102')->value('cargo'));
    }

    public function test_summary_account_with_children_cannot_become_a_detail_account(): void
    {
        $this->signIn();
        $empresa = $this->empresaConCatalogo();
        $padre = $empresa->cuentas()->where('numero', '1100')->first();

        $this->put(route('empresas.cuentas.update', [$empresa, $padre]), [
            'numero' => '1100', 'nombre' => $padre->nombre, 'tipo' => 'detalle',
        ])->assertSessionHas('error');
        $this->assertSame('acumulativa', $padre->fresh()->tipo);
    }

    public function test_recalculate_command_repairs_drifted_balances(): void
    {
        $empresa = $this->empresaConCatalogo();
        $this->postEntry($empresa, '1102', '1101', '75.25');
        // Simulate drift left by the old Livewire edit flow.
        $empresa->cuentas()->where('numero', '1102')->update(['cargo' => '999.00']);
        $empresa->cuentas()->where('numero', '1100')->update(['cargo' => '1.00']);

        $this->artisan('ledger:recalculate-balances', ['empresa' => $empresa->id])->assertSuccessful();

        $this->assertSame('75.25', $empresa->cuentas()->where('numero', '1102')->value('cargo'));
        $this->assertSame('75.25', $empresa->cuentas()->where('numero', '1100')->value('cargo'));
        $this->assertSame('75.25', $empresa->cuentas()->where('numero', '1100')->value('haber'));
        $this->assertSame('0.00', $empresa->cuentas()->where('numero', '1200')->value('cargo'));
    }
}
