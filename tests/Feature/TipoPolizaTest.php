<?php

namespace Tests\Feature;

use App\Services\PolizaService;
use Tests\TestCase;

class TipoPolizaTest extends TestCase
{
    public function test_type_key_is_unique_per_company(): void
    {
        $this->signIn();
        $a = $this->empresaConCatalogo();
        $b = $this->empresaConCatalogo();

        $this->post(route('empresas.tipos-polizas.store', $a), ['tipo' => 'Dr'])->assertSessionHasErrors('tipo');
        $this->post(route('empresas.tipos-polizas.store', $b), ['tipo' => 'Nm', 'descripcion' => 'Nómina'])->assertSessionHasNoErrors();
    }

    public function test_types_of_another_company_are_not_reachable(): void
    {
        $this->signIn();
        $a = $this->empresaConCatalogo();
        $b = $this->empresaConCatalogo();
        $tipoDeB = $b->tipoPolizas()->first();

        $this->get(route('empresas.tipos-polizas.edit', [$a, $tipoDeB]))->assertNotFound();
        $this->delete(route('empresas.tipos-polizas.destroy', [$a, $tipoDeB]))->assertNotFound();
        $this->assertModelExists($tipoDeB);
    }

    public function test_type_in_use_cannot_be_deleted(): void
    {
        $this->signIn();
        $empresa = $this->empresaConCatalogo();
        $tipo = $empresa->tipoPolizas()->first();
        app(PolizaService::class)->create($empresa, [
            'tipo_poliza_id' => $tipo->id, 'descripcion' => 'x', 'fecha' => '2026-01-01',
            'lineas' => [
                ['cuenta_id' => $empresa->cuentas()->where('numero', '1101')->value('id'), 'cargo' => '5', 'abono' => '0'],
                ['cuenta_id' => $empresa->cuentas()->where('numero', '1102')->value('id'), 'cargo' => '0', 'abono' => '5'],
            ],
        ]);

        $this->delete(route('empresas.tipos-polizas.destroy', [$empresa, $tipo]))->assertSessionHas('error');
        $this->assertModelExists($tipo);
    }
}
