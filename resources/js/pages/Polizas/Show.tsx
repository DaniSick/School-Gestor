import { Head } from '@inertiajs/react';
import { Pencil } from 'lucide-react';
import { Badge, ButtonLink, Card, Money } from '@/components/atoms';
import { PageHeader } from '@/components/molecules';
import { DataTable } from '@/components/organisms';
import { formatDate } from '@/lib/format';
import { routes } from '@/lib/routes';
import type { EmpresaRef, LineaPoliza, Poliza } from '@/types';

export default function PolizaShow({ empresa, poliza }: { empresa: EmpresaRef; poliza: Poliza }) {
    return (
        <>
            <Head title={`Póliza #${poliza.id}`} />
            <PageHeader
                title={poliza.descripcion}
                subtitle={`Póliza #${poliza.id} · ${empresa.nombre}`}
                actions={
                    <ButtonLink href={routes.polizas.edit(empresa.id, poliza.id)} variant="secondary">
                        <Pencil className="size-4" /> Editar
                    </ButtonLink>
                }
            />
            <Card className="mb-6 grid grid-cols-2 gap-4 p-5 text-sm md:grid-cols-4">
                <div>
                    <p className="text-slate-500">Fecha</p>
                    <p className="font-medium">{formatDate(poliza.fecha)}</p>
                </div>
                <div>
                    <p className="text-slate-500">Tipo</p>
                    <Badge tone="info">{poliza.tipo_poliza?.tipo}</Badge> {poliza.tipo_poliza?.descripcion}
                </div>
                <div>
                    <p className="text-slate-500">Estado</p>
                    <Badge tone={poliza.finalizado ? 'success' : 'warning'}>{poliza.finalizado ? 'Finalizada' : 'Borrador'}</Badge>
                </div>
                <div>
                    <p className="text-slate-500">Total</p>
                    <Money value={poliza.total_cargos} className="font-medium" />
                </div>
            </Card>
            <DataTable<LineaPoliza>
                rows={poliza.lineas_polizas ?? []}
                rowKey={(l) => l.id}
                empty="Sin líneas."
                columns={[
                    { header: 'Cuenta', cell: (l) => <span className="font-mono">{l.cuenta?.numero}</span> },
                    { header: 'Nombre', cell: (l) => l.cuenta?.nombre },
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
                            <Money value={poliza.total_cargos} />
                        </td>
                        <td className="px-4 py-3 text-right">
                            <Money value={poliza.total_abonos} />
                        </td>
                    </tr>
                }
            />
        </>
    );
}
