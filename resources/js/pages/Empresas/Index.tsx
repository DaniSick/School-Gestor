import { Head } from '@inertiajs/react';
import { ListTree, Pencil, Plus } from 'lucide-react';
import { Badge, ButtonLink } from '@/components/atoms';
import { DeleteButton, PageHeader, Pagination } from '@/components/molecules';
import { DataTable, type Column } from '@/components/organisms';
import { routes } from '@/lib/routes';
import type { Empresa, Paginated } from '@/types';

const columns: Column<Empresa>[] = [
    { header: 'Nombre', cell: (e) => <span className="font-medium text-foreground">{e.nombre}</span> },
    { header: 'RFC', cell: (e) => <span className="font-mono">{e.rfc}</span> },
    { header: 'Representante', cell: (e) => e.representanteLegal },
    { header: 'Estatus', cell: (e) => <Badge variant={e.estatus ? 'success' : 'secondary'}>{e.estatus ? 'Activa' : 'Inactiva'}</Badge> },
    {
        header: 'Acciones',
        align: 'right',
        cell: (e) => (
            <div className="flex justify-end gap-1">
                <ButtonLink href={routes.cuentas.index(e.id)} variant="ghost" size="sm">
                    <ListTree className="size-4" /> Cuentas
                </ButtonLink>
                <ButtonLink href={routes.empresas.edit(e.id)} variant="ghost" size="sm">
                    <Pencil className="size-4" /> Editar
                </ButtonLink>
                <DeleteButton url={routes.empresas.show(e.id)} subject={`la empresa ${e.nombre} y toda su contabilidad`} />
            </div>
        ),
    },
];

export default function EmpresasIndex({ empresas }: { empresas: Paginated<Empresa> }) {
    const nueva = (
        <ButtonLink href={routes.empresas.create()}>
            <Plus className="size-4" /> Nueva empresa
        </ButtonLink>
    );

    return (
        <>
            <Head title="Empresas" />
            <PageHeader title="Empresas" subtitle="Cada empresa lleva su propio catálogo de cuentas y pólizas." actions={nueva} />
            <DataTable rows={empresas.data} columns={columns} rowKey={(e) => e.id} empty="Aún no hay empresas registradas." emptyAction={nueva} after={<Pagination result={empresas} />} />
        </>
    );
}
