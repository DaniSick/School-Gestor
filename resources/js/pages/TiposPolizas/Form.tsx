import { Head, useForm } from '@inertiajs/react';
import type { FormEvent } from 'react';
import { Card, Input, Textarea } from '@/components/atoms';
import { FormActions, FormField, PageHeader } from '@/components/molecules';
import { routes } from '@/lib/routes';
import type { EmpresaRef, TipoPoliza } from '@/types';

export default function TipoPolizaFormPage({ empresa, tipo }: { empresa: EmpresaRef; tipo?: TipoPoliza }) {
    const form = useForm({ tipo: tipo?.tipo ?? '', descripcion: tipo?.descripcion ?? '' });

    const submit = (e: FormEvent) => {
        e.preventDefault();
        if (tipo) form.put(routes.tiposPolizas.show(empresa.id, tipo.id));
        else form.post(routes.tiposPolizas.index(empresa.id));
    };

    const title = tipo ? `Editar tipo ${tipo.tipo}` : 'Nuevo tipo de póliza';

    return (
        <>
            <Head title={title} />
            <PageHeader title={title} subtitle={empresa.nombre} />
            <Card className="max-w-xl p-6">
                <form onSubmit={submit} className="space-y-5">
                    <FormField label="Clave" error={form.errors.tipo} hint="Ej. Ig (ingreso), Eg (egreso), Dr (diario).">
                        <Input required maxLength={20} value={form.data.tipo} onChange={(e) => form.setData('tipo', e.target.value)} />
                    </FormField>
                    <FormField label="Descripción" error={form.errors.descripcion}>
                        <Textarea value={form.data.descripcion} onChange={(e) => form.setData('descripcion', e.target.value)} />
                    </FormField>
                    <FormActions cancelHref={routes.tiposPolizas.index(empresa.id)} processing={form.processing} />
                </form>
            </Card>
        </>
    );
}
