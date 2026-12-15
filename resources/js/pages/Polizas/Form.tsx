import { Head, useForm } from '@inertiajs/react';
import type { FormEvent } from 'react';
import { Card, Input } from '@/components/atoms';
import { FormActions, FormField, OptionSelect, PageHeader } from '@/components/molecules';
import { emptyLine, JournalLinesEditor, useJournalTotals, type LineaForm } from '@/components/organisms';
import { routes } from '@/lib/routes';
import type { CuentaRef, EmpresaRef, PolizaDetalle, TipoPoliza } from '@/types';

interface Props {
    empresa: EmpresaRef;
    tipos: TipoPoliza[];
    cuentas: CuentaRef[];
    poliza?: PolizaDetalle;
    hoy: string;
}

interface PolizaForm {
    tipo_poliza_id: string;
    descripcion: string;
    fecha: string;
    lineas: LineaForm[];
}

export default function PolizaFormPage({ empresa, tipos, cuentas, poliza, hoy }: Props) {
    const form = useForm<PolizaForm>({
        tipo_poliza_id: poliza ? String(poliza.tipo.id) : '',
        descripcion: poliza?.descripcion ?? '',
        fecha: poliza?.fecha ?? hoy,
        lineas: poliza?.lineas.map((l) => ({
            cuenta_id: l.cuenta.id,
            descripcion: l.descripcion ?? '',
            cargo: Number(l.cargo) ? l.cargo : '',
            abono: Number(l.abono) ? l.abono : '',
        })) ?? [emptyLine(), emptyLine()],
    });
    const { cuadra } = useJournalTotals(form.data.lineas);

    const submit = (e: FormEvent) => {
        e.preventDefault();
        // Empty amount inputs are sent as 0 so each line carries both sides explicitly.
        form.transform((d) => ({
            ...d,
            tipo_poliza_id: d.tipo_poliza_id ? Number(d.tipo_poliza_id) : null,
            lineas: d.lineas.map((l) => ({ ...l, cargo: l.cargo || '0', abono: l.abono || '0' })),
        }));
        if (poliza) form.put(routes.polizas.show(empresa.id, poliza.id));
        else form.post(routes.polizas.index(empresa.id));
    };

    const title = poliza ? `Editar póliza #${poliza.id}` : 'Nueva póliza';

    return (
        <>
            <Head title={title} />
            <PageHeader title={title} subtitle={`${empresa.nombre} · los cargos deben ser iguales a los abonos.`} />
            <Card className="p-6">
                <form onSubmit={submit} className="space-y-6">
                    <div className="grid grid-cols-1 gap-5 md:grid-cols-4">
                        <FormField label="Tipo" error={form.errors.tipo_poliza_id}>
                            <OptionSelect
                                value={form.data.tipo_poliza_id}
                                onChange={(value) => form.setData('tipo_poliza_id', value)}
                                placeholder="Selecciona…"
                                options={tipos.map((t) => ({ value: String(t.id), label: [t.tipo, t.descripcion].filter(Boolean).join(' · ') }))}
                            />
                        </FormField>
                        <FormField label="Fecha" error={form.errors.fecha}>
                            <Input type="date" required value={form.data.fecha} onChange={(e) => form.setData('fecha', e.target.value)} />
                        </FormField>
                        <FormField label="Descripción" error={form.errors.descripcion} className="md:col-span-2">
                            <Input required maxLength={255} value={form.data.descripcion} onChange={(e) => form.setData('descripcion', e.target.value)} />
                        </FormField>
                    </div>

                    <JournalLinesEditor
                        lineas={form.data.lineas}
                        cuentas={cuentas}
                        errors={form.errors as Record<string, string | undefined>}
                        onChange={(lineas) => form.setData('lineas', lineas)}
                    />

                    <FormActions cancelHref={routes.polizas.index(empresa.id)} processing={form.processing} submitLabel={cuadra ? 'Guardar póliza' : 'Guardar (no cuadra)'} />
                </form>
            </Card>
        </>
    );
}
