import { Head, Link } from '@inertiajs/react';
import { Pencil, Plus } from 'lucide-react';
import { Badge, ButtonLink, Money } from '@/components/atoms';
import { PageHeader, Pagination } from '@/components/molecules';
import { DataTable } from '@/components/organisms';
import { usePermisos } from '@/hooks/usePermisos';
import { formatDate } from '@/lib/format';
import { routes } from '@/lib/routes';
import type { EmpresaRef, Paginated, Poliza } from '@/types';

export default function PolizasIndex({ empresa, polizas }: { empresa: EmpresaRef; polizas: Paginated<Poliza> }) {
    const editable = usePermisos().puedeEditar(empresa.id);
    const nueva = editable && (
        <ButtonLink href={routes.polizas.create(empresa.id)}>
            <Plus className="size-4" /> Nueva póliza
        </ButtonLink>
    );

    return (
        <>
            <Head title="Pólizas" />
            <PageHeader title="Pólizas" subtitle={empresa.nombre} actions={nueva} />
            <DataTable
                rows={polizas.data}
                rowKey={(p) => p.id}
                empty="No hay pólizas registradas."
                emptyAction={nueva}
                after={<Pagination result={polizas} />}
                columns={[
                    { header: 'Fecha', cell: (p) => formatDate(p.fecha) },
                    { header: 'Tipo', cell: (p) => <Badge variant="info">{p.tipo.tipo}</Badge> },
                    {
                        header: 'Descripción',
                        cell: (p) => (
                            <Link href={routes.polizas.show(empresa.id, p.id)} className="font-medium text-primary hover:underline">
                                {p.descripcion}
                            </Link>
                        ),
                    },
                    { header: 'Cargos', align: 'right', cell: (p) => <Money value={p.totalCargos} /> },
                    { header: 'Abonos', align: 'right', cell: (p) => <Money value={p.totalAbonos} /> },
                    ...(editable
                        ? [
                              {
                                  header: 'Acciones',
                                  align: 'right' as const,
                                  cell: (p: Poliza) => (
                                      <ButtonLink href={routes.polizas.edit(empresa.id, p.id)} variant="ghost" size="sm">
                                          <Pencil className="size-4" /> Editar
                                      </ButtonLink>
                                  ),
                              },
                          ]
                        : []),
                ]}
            />
        </>
    );
}
