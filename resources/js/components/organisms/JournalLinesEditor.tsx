import { Plus, X } from 'lucide-react';
import { Badge, Button, Input, Money } from '@/components/atoms';
import { Combobox } from '@/components/molecules';
import { fromCents, toCents } from '@/lib/format';
import type { CuentaRef } from '@/types';

export interface LineaForm {
    cuenta_id: number | '';
    descripcion: string;
    cargo: string;
    abono: string;
}

export const emptyLine = (): LineaForm => ({ cuenta_id: '', descripcion: '', cargo: '', abono: '' });

interface JournalLinesEditorProps {
    lineas: LineaForm[];
    cuentas: CuentaRef[];
    errors: Record<string, string | undefined>;
    onChange: (lineas: LineaForm[]) => void;
}

/** Totals in cents so the balance check matches the server exactly. */
export function useJournalTotals(lineas: LineaForm[]) {
    const cargos = lineas.reduce((sum, l) => sum + toCents(l.cargo), 0);
    const abonos = lineas.reduce((sum, l) => sum + toCents(l.abono), 0);
    return { cargos, abonos, diferencia: cargos - abonos, cuadra: cargos > 0 && cargos === abonos };
}

/**
 * Editable double-entry lines. Typing a debit clears the credit of the same line (and vice versa),
 * enforcing "one side per line" as the user types; the server validates it again.
 */
export function JournalLinesEditor({ lineas, cuentas, errors, onChange }: JournalLinesEditorProps) {
    const totals = useJournalTotals(lineas);
    const options = cuentas.map((c) => ({ value: String(c.id), label: `${c.numero} · ${c.nombre}` }));

    const update = (index: number, patch: Partial<LineaForm>) =>
        onChange(lineas.map((l, i) => (i === index ? { ...l, ...patch } : l)));

    const setAmount = (index: number, side: 'cargo' | 'abono', value: string) =>
        update(index, side === 'cargo' ? { cargo: value, abono: value ? '' : lineas[index].abono } : { abono: value, cargo: value ? '' : lineas[index].cargo });

    return (
        <div className="space-y-3">
            <div className="overflow-x-auto rounded-lg border">
                <table className="min-w-full text-sm">
                    <thead className="bg-muted/50 text-muted-foreground">
                        <tr>
                            <th className="px-3 py-2 text-left font-semibold">Cuenta</th>
                            <th className="px-3 py-2 text-left font-semibold">Concepto</th>
                            <th className="w-36 px-3 py-2 text-right font-semibold">Cargo</th>
                            <th className="w-36 px-3 py-2 text-right font-semibold">Abono</th>
                            <th className="w-10" />
                        </tr>
                    </thead>
                    <tbody className="divide-y divide-border">
                        {lineas.map((linea, i) => {
                            const err = (field: string) => errors[`lineas.${i}.${field}`];
                            return (
                                <tr key={i} className="align-top">
                                    <td className="min-w-56 px-3 py-2">
                                        <Combobox
                                            aria-label={`Cuenta de la línea ${i + 1}`}
                                            value={String(linea.cuenta_id)}
                                            onChange={(value) => update(i, { cuenta_id: value ? Number(value) : '' })}
                                            options={options}
                                            searchPlaceholder="Número o nombre…"
                                            aria-invalid={err('cuenta_id') ? true : undefined}
                                        />
                                        {err('cuenta_id') && <p className="mt-1 text-xs text-destructive">{err('cuenta_id')}</p>}
                                    </td>
                                    <td className="min-w-48 px-3 py-2">
                                        <Input aria-label={`Concepto de la línea ${i + 1}`} value={linea.descripcion} onChange={(e) => update(i, { descripcion: e.target.value })} />
                                    </td>
                                    {(['cargo', 'abono'] as const).map((side) => (
                                        <td key={side} className="px-3 py-2">
                                            <Input
                                                aria-label={`${side === 'cargo' ? 'Cargo' : 'Abono'} de la línea ${i + 1}`}
                                                type="number"
                                                inputMode="decimal"
                                                min="0"
                                                step="0.01"
                                                className="text-right tabular-nums"
                                                value={linea[side]}
                                                onChange={(e) => setAmount(i, side, e.target.value)}
                                                aria-invalid={err(side) ? true : undefined}
                                            />
                                            {err(side) && <p className="mt-1 text-xs text-destructive">{err(side)}</p>}
                                        </td>
                                    ))}
                                    <td className="px-1 py-2">
                                        <Button
                                            variant="ghost"
                                            size="sm"
                                            aria-label={`Quitar línea ${i + 1}`}
                                            disabled={lineas.length <= 2}
                                            onClick={() => onChange(lineas.filter((_, idx) => idx !== i))}
                                        >
                                            <X className="size-4" />
                                        </Button>
                                    </td>
                                </tr>
                            );
                        })}
                    </tbody>
                    <tfoot className="bg-muted/50 font-semibold">
                        <tr>
                            <td className="px-3 py-2" colSpan={2}>
                                {totals.cuadra ? (
                                    <Badge variant="success">Cuadrada</Badge>
                                ) : totals.cargos === 0 && totals.abonos === 0 ? (
                                    <Badge variant="secondary">Captura los importes</Badge>
                                ) : (
                                    <Badge variant="warning">Diferencia: {fromCents(Math.abs(totals.diferencia))}</Badge>
                                )}
                            </td>
                            <td className="px-3 py-2 text-right">
                                <Money value={fromCents(totals.cargos)} />
                            </td>
                            <td className="px-3 py-2 text-right">
                                <Money value={fromCents(totals.abonos)} />
                            </td>
                            <td />
                        </tr>
                    </tfoot>
                </table>
            </div>
            {errors.lineas && <p className="text-sm text-destructive">{errors.lineas}</p>}
            <Button variant="secondary" size="sm" onClick={() => onChange([...lineas, emptyLine()])}>
                <Plus className="size-4" /> Agregar línea
            </Button>
        </div>
    );
}
