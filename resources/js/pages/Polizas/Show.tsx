import { Head } from '@inertiajs/react';
import { Pencil } from 'lucide-react';
import { Badge, ButtonLink, Card, Money } from '@/components/atoms';
import { PageHeader } from '@/components/molecules';
import { DataTable } from '@/components/organisms';
import { usePermisos } from '@/hooks/usePermisos';
import { formatDate } from '@/lib/format';
import { routes } from '@/lib/routes';
import type { EmpresaRef, LineaPoliza, PolizaDetalle } from '@/types';

export default function PolizaShow({ empresa, poliza }: { empresa: EmpresaRef; poliza: PolizaDetalle }) {
    const editable = usePermisos().puedeEditar(empresa.id);

    return (
        <>
            <Head title={`Póliza #${poliza.id}`} />
            <PageHeader
                title={poliza.descripcion}
                subtitle={`Póliza #${poliza.id} · ${empresa.nombre}`}
                actions={
                    editable && (
                        <ButtonLink href={routes.polizas.edit(empresa.id, poliza.id)} variant="outline">
                            <Pencil className="size-4" /> Editar
                        </ButtonLink>
                    )
                }
            />
            <Card className="mb-6 grid grid-cols-2 gap-4 p-5 text-sm md:grid-cols-4">
                <div>
                    <p className="text-muted-foreground">Fecha</p>
                    <p className="font-medium">{formatDate(poliza.fecha)}</p>
                </div>
                <div>
                    <p className="text-muted-foreground">Tipo</p>
                    <Badge variant="info">{poliza.tipo.tipo}</Badge> {poliza.tipo.descripcion}
                </div>
                <div>
                    <p className="text-muted-foreground">Estado</p>
                    <Badge variant={poliza.finalizado ? 'success' : 'warning'}>{poliza.finalizado ? 'Finalizada' : 'Borrador'}</Badge>
                </div>
                <div>
                    <p className="text-muted-foreground">Total</p>
                    <Money value={poliza.totalCargos} className="font-medium" />
                </div>
            </Card>
            <DataTable<LineaPoliza>
                rows={poliza.lineas}
                rowKey={(l) => l.id}
                empty="Sin líneas."
                columns={[
                    { header: 'Cuenta', cell: (l) => <span className="font-mono">{l.cuenta.numero}</span> },
                    { header: 'Nombre', cell: (l) => l.cuenta.nombre },
                    { header: 'Concepto', cell: (l) => l.descripcion ?? '—' },
                    { header: 'Cargo', align: 'right', cell: (l) => <Money value={l.cargo} /> },
                    { header: 'Abono', align: 'right', cell: (l) => <Money value={l.abono} /> },
                ]}
                footer={
                    <tr>
                        <td className="px-4 py-3" colSpan={3}>
                            Totales
                        </td>
                        <td className="px-4 py-3 text-right">
                            <Money value={poliza.totalCargos} />
                        </td>
                        <td className="px-4 py-3 text-right">
                            <Money value={poliza.totalAbonos} />
                        </td>
                    </tr>
                }
            />
        </>
    );
}
