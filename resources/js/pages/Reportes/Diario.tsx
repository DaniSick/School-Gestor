import { Head } from '@inertiajs/react';
import { Download } from 'lucide-react';
import { Badge, buttonVariants, Card, Money } from '@/components/atoms';
import { EmptyState, PageHeader } from '@/components/molecules';
import { DataTable, ReportFilters } from '@/components/organisms';
import { formatDate } from '@/lib/format';
import { routes } from '@/lib/routes';
import type { EmpresaRef } from '@/types';

interface DiarioLinea {
    cuentaNumero: string;
    cuentaNombre: string;
    descripcion: string | null;
    cargo: string;
    abono: string;
}

interface DiarioPoliza {
    id: number;
    fecha: string;
    tipo: string;
    tipoDescripcion: string | null;
    descripcion: string;
    totalCargos: string;
    totalAbonos: string;
    lineas: DiarioLinea[];
}

interface Props {
    empresa: EmpresaRef;
    reporte: { desde: string; hasta: string; polizas: DiarioPoliza[]; totales: { cargos: string; abonos: string } };
}

export default function Diario({ empresa, reporte }: Props) {
    const pdf = routes.reportes.pdf(empresa.id, 'diario', { desde: reporte.desde, hasta: reporte.hasta });

    return (
        <>
            <Head title="Libro diario" />
            <PageHeader
                title="Libro diario"
                subtitle={`${empresa.nombre} · ${formatDate(reporte.desde)} – ${formatDate(reporte.hasta)}`}
                actions={
                    <a href={pdf} className={buttonVariants({ variant: 'outline' })}>
                        <Download className="size-4" /> Descargar PDF
                    </a>
                }
            />
            <div className="mb-6">
                <ReportFilters action={routes.reportes.diario(empresa.id)} initial={{ desde: reporte.desde, hasta: reporte.hasta }} submitLabel="Actualizar" />
            </div>

            {reporte.polizas.length === 0 ? (
                <Card>
                    <EmptyState title="No hay pólizas en el periodo." />
                </Card>
            ) : (
                <div className="space-y-6">
                    {reporte.polizas.map((p) => (
                        <section key={p.id} aria-label={`Póliza ${p.id}`}>
                            <h2 className="mb-2 flex flex-wrap items-center gap-2 text-sm">
                                <span className="font-medium text-foreground">{formatDate(p.fecha)}</span>
                                <Badge variant="info">{p.tipo}</Badge>
                                <span className="text-muted-foreground">{p.descripcion}</span>
                            </h2>
                            <DataTable
                                rows={p.lineas}
                                rowKey={(l) => `${l.cuentaNumero}-${l.cargo}-${l.abono}-${l.descripcion}`}
                                empty="Sin líneas."
                                columns={[
                                    { header: 'Cuenta', cell: (l) => <span className="font-mono">{l.cuentaNumero}</span> },
                                    { header: 'Nombre', cell: (l) => l.cuentaNombre },
                                    { header: 'Concepto', cell: (l) => l.descripcion ?? '—' },
                                    { header: 'Cargo', align: 'right', cell: (l) => <Money value={l.cargo} /> },
                                    { header: 'Abono', align: 'right', cell: (l) => <Money value={l.abono} /> },
                                ]}
                            />
                        </section>
                    ))}
                    <Card className="flex-row justify-end gap-8 p-4 text-sm font-semibold">
                        <span>
                            Total cargos: <Money value={reporte.totales.cargos} />
                        </span>
                        <span>
                            Total abonos: <Money value={reporte.totales.abonos} />
                        </span>
                    </Card>
                </div>
            )}
        </>
    );
}
