<?php

namespace App\Services;

use App\Models\ContenedorPoliza;
use App\Models\Empresa;
use App\Support\Money;
use Illuminate\Support\Collection;
use Illuminate\Support\Facades\DB;

/**
 * Posts and edits journal entries (pólizas). Balance bookkeeping is delegated to AccountBalances.
 * Posted entries are corrected by editing, never deleted (accounting audit trail).
 *
 * Every write runs in a single transaction: either the entry, its lines and all
 * balance updates are committed together, or nothing is.
 */
class PolizaService
{
    public function __construct(private readonly AccountBalances $balances) {}

    /**
     * @param  array{tipo_poliza_id:int, descripcion:string, fecha:string, lineas: list<array{cuenta_id:int, descripcion:?string, cargo:string|float, abono:string|float}>}  $data
     */
    public function create(Empresa $empresa, array $data): ContenedorPoliza
    {
        return DB::transaction(function () use ($empresa, $data) {
            $lineas = $this->normalizeLines($data['lineas']);

            $poliza = $empresa->polizas()->create([
                'tipo_poliza_id' => $data['tipo_poliza_id'],
                'descripcion' => $data['descripcion'],
                'fecha' => $data['fecha'],
                ...$this->totals($lineas),
                'finalizado' => true,
            ]);

            $poliza->lineasPolizas()->createMany($lineas->all());
            $this->balances->apply($empresa, $lineas, 1);

            return $poliza;
        });
    }

    /**
     * Replaces header and lines, reversing the previous lines' effect on balances first.
     */
    public function update(ContenedorPoliza $poliza, array $data): ContenedorPoliza
    {
        return DB::transaction(function () use ($poliza, $data) {
            $poliza = ContenedorPoliza::query()->lockForUpdate()->findOrFail($poliza->id);
            $empresa = $poliza->empresa;

            $previous = $poliza->lineasPolizas()->get(['cuenta_id', 'cargo', 'abono']);
            $this->balances->apply($empresa, $previous, -1);
            $poliza->lineasPolizas()->delete();

            $lineas = $this->normalizeLines($data['lineas']);
            $poliza->update([
                'tipo_poliza_id' => $data['tipo_poliza_id'],
                'descripcion' => $data['descripcion'],
                'fecha' => $data['fecha'],
                ...$this->totals($lineas),
            ]);
            $poliza->lineasPolizas()->createMany($lineas->all());
            $this->balances->apply($empresa, $lineas, 1);

            return $poliza;
        });
    }

    /**
     * @param  list<array<string, mixed>>  $lineas
     * @return Collection<int, array{cuenta_id:int, descripcion:?string, cargo:string, abono:string}>
     */
    private function normalizeLines(array $lineas): Collection
    {
        return collect($lineas)->map(fn (array $l) => [
            'cuenta_id' => (int) $l['cuenta_id'],
            'descripcion' => $l['descripcion'] ?? null,
            'cargo' => Money::fromCents(Money::toCents($l['cargo'] ?? 0)),
            'abono' => Money::fromCents(Money::toCents($l['abono'] ?? 0)),
        ])->values();
    }

    /** @return array{total_cargos:string, total_abonos:string} */
    private function totals(Collection $lineas): array
    {
        return [
            'total_cargos' => Money::fromCents($lineas->sum(fn ($l) => Money::toCents($l['cargo']))),
            'total_abonos' => Money::fromCents($lineas->sum(fn ($l) => Money::toCents($l['abono']))),
        ];
    }
}
