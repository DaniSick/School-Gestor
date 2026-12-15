import { Head, useForm } from '@inertiajs/react';
import type { FormEvent } from 'react';
import { Card, Checkbox, Input } from '@/components/atoms';
import { FormActions, FormField, PageHeader } from '@/components/molecules';
import { routes } from '@/lib/routes';
import type { Empresa } from '@/types';

/** Field names the accounting core expects (and uses as keys for validation errors). */
interface EmpresaForm {
    nombre: string;
    razon_social: string;
    rfc: string;
    direccion: string;
    telefono: string;
    email: string;
    representante_legal: string;
    fecha_creacion: string;
    estatus: boolean;
}

const textFields: { key: Exclude<keyof EmpresaForm, 'estatus'>; label: string; type?: string; wide?: boolean }[] = [
    { key: 'nombre', label: 'Nombre comercial' },
    { key: 'razon_social', label: 'Razón social' },
    { key: 'rfc', label: 'RFC' },
    { key: 'representante_legal', label: 'Representante legal' },
    { key: 'email', label: 'Correo electrónico', type: 'email' },
    { key: 'telefono', label: 'Teléfono', type: 'tel' },
    { key: 'fecha_creacion', label: 'Fecha de constitución', type: 'date' },
    { key: 'direccion', label: 'Dirección', wide: true },
];

export default function EmpresaFormPage({ empresa }: { empresa?: Empresa }) {
    const form = useForm<EmpresaForm>({
        nombre: empresa?.nombre ?? '',
        razon_social: empresa?.razonSocial ?? '',
        rfc: empresa?.rfc ?? '',
        direccion: empresa?.direccion ?? '',
        telefono: empresa?.telefono ?? '',
        email: empresa?.email ?? '',
        representante_legal: empresa?.representanteLegal ?? '',
        fecha_creacion: empresa?.fechaCreacion ?? '',
        estatus: empresa?.estatus ?? true,
    });

    const submit = (e: FormEvent) => {
        e.preventDefault();
        if (empresa) form.put(routes.empresas.show(empresa.id));
        else form.post(routes.empresas.index());
    };

    const title = empresa ? `Editar ${empresa.nombre}` : 'Nueva empresa';

    return (
        <>
            <Head title={title} />
            <PageHeader title={title} subtitle={empresa ? undefined : 'Se creará con un catálogo de cuentas y tipos de póliza base.'} />
            <Card className="p-6">
                <form onSubmit={submit} className="grid grid-cols-1 gap-5 md:grid-cols-2">
                    {textFields.map((f) => (
                        <FormField key={f.key} label={f.label} error={form.errors[f.key]} className={f.wide ? 'md:col-span-2' : undefined}>
                            <Input type={f.type ?? 'text'} required value={form.data[f.key]} onChange={(e) => form.setData(f.key, e.target.value)} />
                        </FormField>
                    ))}
                    <div className="md:col-span-2">
                        <Checkbox id="estatus" label="Empresa activa" checked={form.data.estatus} onChange={(e) => form.setData('estatus', e.target.checked)} />
                    </div>
                    <div className="md:col-span-2">
                        <FormActions cancelHref={routes.empresas.index()} processing={form.processing} />
                    </div>
                </form>
            </Card>
        </>
    );
}
