import { Head, useForm } from '@inertiajs/react';
import type { FormEvent } from 'react';
import { Card, Input } from '@/components/atoms';
import { Combobox, FormActions, FormField, OptionSelect, PageHeader } from '@/components/molecules';
import { routes } from '@/lib/routes';
import type { Cuenta, CuentaRef, EmpresaRef, TipoCuenta } from '@/types';

interface Props {
    empresa: EmpresaRef;
    cuenta?: Pick<Cuenta, 'id' | 'numero' | 'nombre' | 'tipo' | 'parentId'>;
    padres: CuentaRef[];
}

export default function CuentaFormPage({ empresa, cuenta, padres }: Props) {
    const form = useForm({
        numero: cuenta?.numero ?? '',
        nombre: cuenta?.nombre ?? '',
        tipo: (cuenta?.tipo ?? 'detalle') as TipoCuenta,
        parent_id: cuenta?.parentId ? String(cuenta.parentId) : '',
    });

    const submit = (e: FormEvent) => {
        e.preventDefault();
        form.transform((d) => ({ ...d, parent_id: d.parent_id ? Number(d.parent_id) : null }) as never);
        if (cuenta) form.put(routes.cuentas.show(empresa.id, cuenta.id));
        else form.post(routes.cuentas.index(empresa.id));
    };

    const title = cuenta ? `Editar cuenta ${cuenta.numero}` : 'Nueva cuenta';

    return (
        <>
            <Head title={title} />
            <PageHeader title={title} subtitle={empresa.nombre} />
            <Card className="max-w-2xl p-6">
                <form onSubmit={submit} className="grid grid-cols-1 gap-5 sm:grid-cols-2">
                    <FormField label="Número" error={form.errors.numero}>
                        <Input required className="font-mono" value={form.data.numero} onChange={(e) => form.setData('numero', e.target.value)} />
                    </FormField>
                    <FormField label="Tipo" error={form.errors.tipo} hint="Solo las cuentas de detalle reciben movimientos.">
                        <OptionSelect
                            value={form.data.tipo}
                            onChange={(value) => form.setData('tipo', value as TipoCuenta)}
                            options={[
                                { value: 'detalle', label: 'Detalle' },
                                { value: 'acumulativa', label: 'Acumulativa' },
                            ]}
                        />
                    </FormField>
                    <FormField label="Nombre" error={form.errors.nombre} className="sm:col-span-2">
                        <Input required value={form.data.nombre} onChange={(e) => form.setData('nombre', e.target.value)} />
                    </FormField>
                    <FormField label="Cuenta padre" error={form.errors.parent_id} className="sm:col-span-2">
                        <Combobox
                            value={form.data.parent_id}
                            onChange={(value) => form.setData('parent_id', value)}
                            emptyOption="Sin padre (cuenta de mayor)"
                            searchPlaceholder="Número o nombre…"
                            options={padres.map((p) => ({ value: String(p.id), label: `${p.numero} · ${p.nombre}` }))}
                        />
                    </FormField>
                    <div className="sm:col-span-2">
                        <FormActions cancelHref={routes.cuentas.index(empresa.id)} processing={form.processing} />
                    </div>
                </form>
            </Card>
        </>
    );
}
