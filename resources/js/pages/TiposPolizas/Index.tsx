import { Head } from '@inertiajs/react';
import { Pencil, Plus } from 'lucide-react';
import { Badge, ButtonLink } from '@/components/atoms';
import { DeleteButton, PageHeader } from '@/components/molecules';
import { DataTable } from '@/components/organisms';
import { usePermisos } from '@/hooks/usePermisos';
import { routes } from '@/lib/routes';
import type { EmpresaRef, TipoPoliza } from '@/types';

export default function TiposPolizasIndex({ empresa, tipos }: { empresa: EmpresaRef; tipos: TipoPoliza[] }) {
    const editable = usePermisos().puedeEditar(empresa.id);

    return (
        <>
            <Head title="Tipos de póliza" />
            <PageHeader
                title="Tipos de póliza"
                subtitle={empresa.nombre}
                actions={
                    editable && (
                        <ButtonLink href={routes.tiposPolizas.create(empresa.id)}>
                            <Plus className="size-4" /> Nuevo tipo
                        </ButtonLink>
                    )
                }
            />
            <DataTable
                rows={tipos}
                rowKey={(t) => t.id}
                empty="No hay tipos de póliza."
                columns={[
                    { header: 'Clave', cell: (t) => <Badge variant="info">{t.tipo}</Badge> },
                    { header: 'Descripción', cell: (t) => t.descripcion ?? '—' },
                    ...(editable
                        ? [
                              {
                                  header: 'Acciones',
                                  align: 'right' as const,
                                  cell: (t: TipoPoliza) => (
                                      <div className="flex justify-end gap-1">
                                          <ButtonLink href={routes.tiposPolizas.edit(empresa.id, t.id)} variant="ghost" size="sm">
                                              <Pencil className="size-4" /> Editar
                                          </ButtonLink>
                                          <DeleteButton url={routes.tiposPolizas.show(empresa.id, t.id)} subject={`el tipo ${t.tipo}`} />
                                      </div>
                                  ),
                              },
                          ]
                        : []),
                ]}
            />
        </>
    );
}
