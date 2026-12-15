import { Head } from '@inertiajs/react';
import { Pencil, Plus } from 'lucide-react';
import { Badge, ButtonLink } from '@/components/atoms';
import { DeleteButton, PageHeader } from '@/components/molecules';
import { DataTable } from '@/components/organisms';
import { routes } from '@/lib/routes';
import type { EmpresaRef, TipoPoliza } from '@/types';

export default function TiposPolizasIndex({ empresa, tipos }: { empresa: EmpresaRef; tipos: TipoPoliza[] }) {
    return (
        <>
            <Head title="Tipos de póliza" />
            <PageHeader
                title="Tipos de póliza"
                subtitle={empresa.nombre}
                actions={
                    <ButtonLink href={routes.tiposPolizas.create(empresa.id)}>
                        <Plus className="size-4" /> Nuevo tipo
                    </ButtonLink>
                }
            />
            <DataTable
                rows={tipos}
                rowKey={(t) => t.id}
                empty="No hay tipos de póliza."
                columns={[
                    { header: 'Clave', cell: (t) => <Badge variant="info">{t.tipo}</Badge> },
                    { header: 'Descripción', cell: (t) => t.descripcion ?? '—' },
                    {
                        header: 'Acciones',
                        align: 'right',
                        cell: (t) => (
                            <div className="flex justify-end gap-1">
                                <ButtonLink href={routes.tiposPolizas.edit(empresa.id, t.id)} variant="ghost" size="sm">
                                    <Pencil className="size-4" /> Editar
                                </ButtonLink>
                                <DeleteButton url={routes.tiposPolizas.show(empresa.id, t.id)} subject={`el tipo ${t.tipo}`} />
                            </div>
                        ),
                    },
                ]}
            />
        </>
    );
}
