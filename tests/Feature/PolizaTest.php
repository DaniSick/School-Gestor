<?php

namespace Tests\Feature;

use Illuminate\Support\Facades\Http;
use Inertia\Testing\AssertableInertia as Assert;
use Tests\TestCase;

class PolizaTest extends TestCase
{
    private array $tipo = ['id' => 3, 'tipo' => 'Dr', 'descripcion' => 'Diario'];

    private array $form = [
        'tipo_poliza_id' => 3, 'descripcion' => 'Depósito', 'fecha' => '2026-03-15',
        'lineas' => [
            ['cuenta_id' => 2, 'descripcion' => null, 'cargo' => '10.50', 'abono' => '0'],
            ['cuenta_id' => 4, 'descripcion' => 'Retiro', 'cargo' => '0', 'abono' => '10.50'],
        ],
    ];

    private function summary(): array
    {
        return ['id' => 8, 'fecha' => '2026-03-15', 'descripcion' => 'Depósito', 'totalCargos' => '10.50', 'totalAbonos' => '10.50', 'finalizado' => true, 'tipo' => $this->tipo];
    }

    private function detail(): array
    {
        return $this->summary() + ['lineas' => [
            ['id' => 1, 'descripcion' => null, 'cargo' => '10.50', 'abono' => '0.00', 'cuenta' => ['id' => 2, 'numero' => '1102', 'nombre' => 'Bancos']],
            ['id' => 2, 'descripcion' => 'Retiro', 'cargo' => '0.00', 'abono' => '10.50', 'cuenta' => ['id' => 4, 'numero' => '1101', 'nombre' => 'Caja']],
        ]];
    }

    protected function setUp(): void
    {
        parent::setUp();
        $this->signIn();
        $this->ledger('GET', '/empresas/1/tipos-polizas', [$this->tipo]);
        $this->ledger('GET', '/empresas/1/cuentas/options', [['id' => 2, 'numero' => '1102', 'nombre' => 'Bancos']]);
        $this->ledger('GET', '/empresas/1/polizas/8', $this->detail());
    }

    public function test_pages_receive_their_data(): void
    {
        $this->travelTo('2026-03-20 12:00:00');
        $this->ledger('GET', '/empresas/1/polizas', ['data' => [$this->summary()], 'page' => 1, 'size' => 25, 'total' => 1, 'lastPage' => 1]);

        $this->get(route('empresas.polizas.index', 1))->assertInertia(fn (Assert $page) => $page
            ->component('Polizas/Index')->where('polizas.data.0.tipo.tipo', 'Dr'));
        $this->get(route('empresas.polizas.create', 1))->assertInertia(fn (Assert $page) => $page
            ->component('Polizas/Form')->where('hoy', '2026-03-20')->has('tipos', 1)->has('cuentas', 1)->missing('poliza'));
        $this->get(route('empresas.polizas.show', [1, 8]))->assertInertia(fn (Assert $page) => $page
            ->component('Polizas/Show')->has('poliza.lineas', 2));
        $this->get(route('empresas.polizas.edit', [1, 8]))->assertInertia(fn (Assert $page) => $page
            ->component('Polizas/Form')->where('poliza.lineas.0.cuenta.numero', '1102'));
    }

    public function test_posting_and_editing_forward_header_and_lines_without_extra_fields(): void
    {
        $user = $this->signIn();
        $this->ledger('POST', '/empresas/1/polizas', $this->detail(), 201);
        $this->ledger('PUT', '/empresas/1/polizas/8', $this->detail());
        $tampered = $this->form + ['finalizado' => false, 'total_cargos' => '1'];
        $tampered['lineas'][0]['contenedor_poliza_id'] = 99;

        $this->post(route('empresas.polizas.store', 1), $tampered)->assertRedirect(route('empresas.polizas.index', 1));
        $this->put(route('empresas.polizas.update', [1, 8]), $this->form)->assertRedirect(route('empresas.polizas.index', 1));

        $this->assertLedgerReceived('POST', '/empresas/1/polizas', $this->form);
        $this->assertLedgerReceived('PUT', '/empresas/1/polizas/8', $this->form);
        // The core's audit log depends on it.
        Http::assertSent(fn ($request) => $request->method() === 'POST' && $request->hasHeader('X-User-Id', (string) $user->id));
    }

    public function test_line_errors_keep_their_position(): void
    {
        $this->ledgerError('POST', '/empresas/1/polizas', 400, 'validation_failed', 'Los datos no son válidos.', [
            'lineas.1.cargo' => ['Cada línea debe tener cargo o abono, no ambos.'],
            'lineas' => ['Los totales de cargos y abonos deben ser iguales.'],
        ]);

        $this->post(route('empresas.polizas.store', 1), $this->form)->assertSessionHasErrors(['lineas.1.cargo', 'lineas']);
    }

    public function test_a_failed_write_is_never_retried(): void
    {
        $this->ledgerRaw('POST', '/empresas/1/polizas', 'gateway timeout', 504);

        $this->from(route('empresas.polizas.create', 1))->post(route('empresas.polizas.store', 1), $this->form)
            ->assertRedirect(route('empresas.polizas.create', 1))
            // It may have been saved, so the message must not invite a blind retry.
            ->assertSessionHas('error', 'No pudimos confirmar si la operación se guardó. Revisa la lista antes de volver a intentarlo.');

        $this->assertSame(1, $this->ledgerCalls('POST', '/empresas/1/polizas'));
    }

    public function test_posted_entries_have_no_delete_route(): void
    {
        $this->delete('/empresas/1/polizas/8')->assertMethodNotAllowed();
    }
}
