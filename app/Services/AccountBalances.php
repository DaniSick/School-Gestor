<?php

namespace App\Services;

use App\Models\Cuenta;
use App\Models\Empresa;
use App\Models\LineaPoliza;
use App\Support\Money;
use Illuminate\Support\Collection;
use Illuminate\Support\Facades\DB;

/**
 * Single owner of the denormalized balances in cuentas.cargo / cuentas.haber.
 *
 * Every account stores the sum of its own movements plus those of all its descendants,
 * so summary accounts can be read without walking the tree.
 */
class AccountBalances
{
    /**
     * Adds (sign = 1) or reverses (sign = -1) journal lines on each account and its ancestors.
     * One query loads the hierarchy; one UPDATE per affected account.
     *
     * @param  iterable<array{cuenta_id:int|string, cargo:string|int|float, abono:string|int|float}|LineaPoliza>  $lineas
     */
    public function apply(Empresa $empresa, iterable $lineas, int $sign): void
    {
        $deltas = [];
        $parents = null;

        foreach ($lineas as $linea) {
            $linea = $linea instanceof LineaPoliza ? $linea->only(['cuenta_id', 'cargo', 'abono']) : $linea;
            $parents ??= $this->parents($empresa);
            $this->accumulate($deltas, $parents, (int) $linea['cuenta_id'], $sign * Money::toCents($linea['cargo']), $sign * Money::toCents($linea['abono']));
        }

        foreach ($deltas as $cuentaId => $delta) {
            if ($delta['cargo'] === 0 && $delta['haber'] === 0) {
                continue;
            }
            Cuenta::query()->whereKey($cuentaId)->incrementEach([
                'cargo' => Money::fromCents($delta['cargo']),
                'haber' => Money::fromCents($delta['haber']),
            ]);
        }
    }

    /**
     * Rebuilds every balance of a company from its finalized journal lines.
     * Used after re-parenting accounts and to repair historical drift (ledger:recalculate-balances).
     */
    public function recalculate(Empresa $empresa): void
    {
        DB::transaction(function () use ($empresa) {
            $parents = $this->parents($empresa);

            // One aggregate query: movements per detail account.
            $totals = LineaPoliza::query()
                ->join('contenedores_polizas as p', 'p.id', '=', 'lineas_polizas.contenedor_poliza_id')
                ->where('p.empresa_id', $empresa->id)
                ->where('p.finalizado', true)
                ->groupBy('lineas_polizas.cuenta_id')
                ->selectRaw('lineas_polizas.cuenta_id as cuenta_id, SUM(lineas_polizas.cargo) as cargo, SUM(lineas_polizas.abono) as abono')
                ->get();

            $deltas = array_fill_keys($parents->keys()->all(), ['cargo' => 0, 'haber' => 0]);
            foreach ($totals as $row) {
                $this->accumulate($deltas, $parents, (int) $row->cuenta_id, Money::toCents((string) $row->cargo), Money::toCents((string) $row->abono));
            }

            foreach ($deltas as $cuentaId => $balance) {
                Cuenta::query()->whereKey($cuentaId)->update([
                    'cargo' => Money::fromCents($balance['cargo']),
                    'haber' => Money::fromCents($balance['haber']),
                ]);
            }
        });
    }

    /** @return Collection<int, int|null> account id => parent id */
    private function parents(Empresa $empresa): Collection
    {
        return Cuenta::query()->where('empresa_id', $empresa->id)->pluck('parent_id', 'id');
    }

    /**
     * Walks from the account to the root adding the amounts; the visited set guards against cycles.
     *
     * @param  array<int, array{cargo:int, haber:int}>  $deltas
     */
    private function accumulate(array &$deltas, Collection $parents, int $cuentaId, int $cargo, int $haber): void
    {
        $visited = [];
        for ($id = $cuentaId; $id && ! isset($visited[$id]); $id = (int) ($parents[$id] ?? 0)) {
            $visited[$id] = true;
            $deltas[$id]['cargo'] = ($deltas[$id]['cargo'] ?? 0) + $cargo;
            $deltas[$id]['haber'] = ($deltas[$id]['haber'] ?? 0) + $haber;
        }
    }
}
