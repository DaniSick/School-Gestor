<?php

namespace Tests\Feature;

use App\Models\ContenedorPoliza;
use App\Models\Cuenta;
use App\Models\Empresa;
use Tests\TestCase;

class PolizaTest extends TestCase
{
    private Empresa $empresa;

    protected function setUp(): void
    {
        parent::setUp();
        $this->signIn();
        $this->empresa = $this->empresaConCatalogo();
    }

    private function cuenta(string $numero): Cuenta
    {
        return $this->empresa->cuentas()->where('numero', $numero)->firstOrFail();
    }

    private function payload(array $lineas, array $overrides = []): array
    {
        return $overrides + [
            'tipo_poliza_id' => $this->empresa->tipoPolizas()->firstWhere('tipo', 'Dr')->id,
            'descripcion' => 'Depósito a bancos',
            'fecha' => '2026-03-15',
            'lineas' => $lineas,
        ];
    }

    private function linea(string $numero, string $cargo, string $abono): array
    {
        return ['cuenta_id' => $this->cuenta($numero)->id, 'descripcion' => null, 'cargo' => $cargo, 'abono' => $abono];
    }

    public function test_posting_a_balanced_entry_updates_accounts_and_their_ancestors(): void
    {
        $this->post(route('empresas.polizas.store', $this->empresa), $this->payload([
            $this->linea('1102', '1500.50', '0'),
            $this->linea('1101', '0', '1500.50'),
        ]))->assertSessionHasNoErrors()->assertRedirect(route('empresas.polizas.index', $this->empresa));

        $poliza = ContenedorPoliza::sole();
        $this->assertSame('1500.50', $poliza->total_cargos);
        $this->assertTrue($poliza->finalizado);

        $this->assertSame('1500.50', $this->cuenta('1102')->cargo);
        $this->assertSame('1500.50', $this->cuenta('1101')->haber);
        // Parent 1100 rolls up both children.
        $this->assertSame('1500.50', $this->cuenta('1100')->cargo);
        $this->assertSame('1500.50', $this->cuenta('1100')->haber);
    }

    public function test_unbalanced_entries_are_rejected(): void
    {
        $this->post(route('empresas.polizas.store', $this->empresa), $this->payload([
            $this->linea('1102', '100', '0'),
            $this->linea('1101', '0', '99.99'),
        ]))->assertSessionHasErrors('lineas');

        $this->assertDatabaseCount('contenedores_polizas', 0);
    }

    public function test_a_line_cannot_have_both_or_neither_side(): void
    {
        $this->post(route('empresas.polizas.store', $this->empresa), $this->payload([
            $this->linea('1102', '100', '100'),
            $this->linea('1101', '0', '0'),
        ]))->assertSessionHasErrors(['lineas.0.cargo', 'lineas.1.cargo']);
    }

    public function test_only_detail_accounts_of_the_same_company_can_be_used(): void
    {
        $otra = $this->empresaConCatalogo();
        $ajena = $otra->cuentas()->where('numero', '1101')->first();

        $this->post(route('empresas.polizas.store', $this->empresa), $this->payload([
            ['cuenta_id' => $ajena->id, 'cargo' => '10', 'abono' => '0'],
            $this->linea('1100', '0', '10'), // summary account
        ]))->assertSessionHasErrors(['lineas.0.cuenta_id', 'lineas.1.cuenta_id']);
    }

    public function test_journal_type_must_belong_to_the_company(): void
    {
        $otra = $this->empresaConCatalogo();

        $this->post(route('empresas.polizas.store', $this->empresa), $this->payload(
            [$this->linea('1102', '10', '0'), $this->linea('1101', '0', '10')],
            ['tipo_poliza_id' => $otra->tipoPolizas()->first()->id],
        ))->assertSessionHasErrors('tipo_poliza_id');
    }

    public function test_editing_an_entry_reverses_the_previous_balances(): void
    {
        $this->post(route('empresas.polizas.store', $this->empresa), $this->payload([
            $this->linea('1102', '100', '0'),
            $this->linea('1101', '0', '100'),
        ]));
        $poliza = ContenedorPoliza::sole();

        $this->put(route('empresas.polizas.update', [$this->empresa, $poliza]), $this->payload([
            $this->linea('1201', '40', '0'),
            $this->linea('1101', '0', '40'),
        ]))->assertSessionHasNoErrors();

        $this->assertSame('0.00', $this->cuenta('1102')->cargo, 'old debit reversed');
        $this->assertSame('40.00', $this->cuenta('1101')->haber);
        $this->assertSame('40.00', $this->cuenta('1201')->cargo);
        $this->assertSame('40.00', $this->cuenta('1200')->cargo, 'new parent updated');
        $this->assertSame('0.00', $this->cuenta('1100')->cargo, 'old parent reversed');
        $this->assertSame('40.00', $poliza->fresh()->total_cargos);
        $this->assertSame(2, $poliza->lineasPolizas()->count());
    }

    public function test_posted_entries_cannot_be_deleted(): void
    {
        $this->post(route('empresas.polizas.store', $this->empresa), $this->payload([
            $this->linea('1102', '10', '0'),
            $this->linea('1101', '0', '10'),
        ]));
        $poliza = ContenedorPoliza::sole();

        $this->delete("/empresas/{$this->empresa->id}/polizas/{$poliza->id}")->assertMethodNotAllowed();
        $this->assertModelExists($poliza);
    }

    public function test_non_numeric_ids_are_validation_errors_not_database_errors(): void
    {
        $this->post(route('empresas.polizas.store', $this->empresa), $this->payload(
            [['cuenta_id' => 'abc', 'cargo' => '10', 'abono' => '0'], $this->linea('1101', '0', '10')],
            ['tipo_poliza_id' => 'x'],
        ))->assertSessionHasErrors(['tipo_poliza_id', 'lineas.0.cuenta_id']);

        $this->get('/empresas/abc/polizas')->assertNotFound();
    }

    public function test_entries_of_another_company_are_not_reachable(): void
    {
        $otra = $this->empresaConCatalogo();
        $this->post(route('empresas.polizas.store', $this->empresa), $this->payload([
            $this->linea('1102', '10', '0'),
            $this->linea('1101', '0', '10'),
        ]));
        $poliza = ContenedorPoliza::sole();

        $this->get(route('empresas.polizas.show', [$otra, $poliza]))->assertNotFound();
        $this->put(route('empresas.polizas.update', [$otra, $poliza]), [])->assertNotFound();
    }
}
