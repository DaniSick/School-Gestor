<?php

namespace Tests\Feature;

use App\Models\Empresa;
use Inertia\Testing\AssertableInertia as Assert;
use Tests\TestCase;

class EmpresaTest extends TestCase
{
    private array $payload = [
        'nombre' => 'Acme', 'razon_social' => 'Acme S.A. de C.V.', 'rfc' => 'acm010101ab1',
        'direccion' => 'Calle 1', 'telefono' => '5550000000', 'email' => 'acme@example.com',
        'representante_legal' => 'Juan', 'fecha_creacion' => '2020-01-01', 'estatus' => true,
    ];

    public function test_index_lists_companies(): void
    {
        $this->signIn();
        Empresa::factory()->count(2)->create();

        $this->get(route('empresas.index'))->assertInertia(fn (Assert $page) => $page
            ->component('Empresas/Index')
            ->has('empresas.data', 2)
            // Regression: the switcher list must survive next to the paginated page prop.
            ->has('empresasDisponibles', 2)
            ->has('empresasDisponibles.0', fn (Assert $empresa) => $empresa->hasAll(['id', 'nombre'])));
    }

    public function test_creating_a_company_seeds_chart_of_accounts_and_journal_types(): void
    {
        $this->signIn();

        $this->post(route('empresas.store'), $this->payload)->assertRedirect(route('empresas.index'));

        $empresa = Empresa::firstWhere('nombre', 'Acme');
        $this->assertSame('ACM010101AB1', $empresa->rfc, 'RFC is normalized to upper case');
        $this->assertSame(9, $empresa->cuentas()->count());
        $this->assertEqualsCanonicalizing(['Eg', 'Ig', 'Dr'], $empresa->tipoPolizas()->pluck('tipo')->all());
    }

    public function test_rfc_must_be_valid_and_unique(): void
    {
        $this->signIn();
        Empresa::factory()->create(['rfc' => 'ACM010101AB1']);

        $this->post(route('empresas.store'), $this->payload)->assertSessionHasErrors('rfc');
        $this->post(route('empresas.store'), ['rfc' => 'bad'] + $this->payload)->assertSessionHasErrors('rfc');

        app()->setLocale('es');
        $this->post(route('empresas.store'), ['rfc' => 'bad'] + $this->payload)
            ->assertSessionHasErrors(['rfc' => 'El formato del campo RFC no es válido.']);
    }

    public function test_company_can_be_updated_keeping_its_own_unique_values(): void
    {
        $this->signIn();
        $empresa = Empresa::factory()->create(['nombre' => 'Acme', 'rfc' => 'ACM010101AB1']);

        $this->put(route('empresas.update', $empresa), ['telefono' => '5551111111'] + $this->payload)
            ->assertSessionHasNoErrors();

        $this->assertSame('5551111111', $empresa->fresh()->telefono);
    }
}
