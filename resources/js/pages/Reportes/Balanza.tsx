import { Head } from '@inertiajs/react';
import { Download } from 'lucide-react';
import { buttonVariants, Money } from '@/components/atoms';
import { PageHeader } from '@/components/molecules';
import { DataTable, ReportFilters } from '@/components/organisms';
import { formatDate } from '@/lib/format';
import { routes } from '@/lib/routes';
import type { EmpresaRef } from '@/types';

interface BalanzaCuenta {
    id: number;
    numero: string;
    nombre: string;
    cargosPeriodo: string;
    abonosPeriodo: string;
    saldo: string;
}

interface Props {
    empresa: EmpresaRef;
    reporte: { desde: string; hasta: string; cuentas: BalanzaCuenta[]; totales: { cargosPeriodo: string; abonosPeriodo: string; saldo: string } };
    filtros: { desde: string; hasta: string; incluirSinMovimientos?: string };
}

export default function Balanza({ empresa, reporte, filtros }: Props) {
    const incluir = filtros.incluirSinMovimientos === '1' || filtros.incluirSinMovimientos === 'true';
    const pdf = routes.reportes.pdf(empresa.id, 'balanza', { desde: reporte.desde, hasta: reporte.hasta, incluirSinMovimientos: incluir ? '1' : '0' });

    return (
        <>
            <Head title="Balanza de comprobación" />
            <PageHeader
                title="Balanza de comprobación"
                subtitle={`${empresa.nombre} · ${formatDate(reporte.desde)} – ${formatDate(reporte.hasta)}`}
                actions={
                    // Plain anchor: a file download must not go through Inertia's XHR.
                    <a href={pdf} className={buttonVariants({ variant: 'outline' })}>
                        <Download className="size-4" /> Descargar PDF
                    </a>
                }
            />
            <div className="mb-6">
                <ReportFilters action={routes.reportes.balanza(empresa.id)} initial={{ desde: reporte.desde, hasta: reporte.hasta, incluirSinMovimientos: incluir }} showEmptyToggle submitLabel="Actualizar" />
            </div>
            <DataTable
                rows={reporte.cuentas}
                rowKey={(c) => c.id}
                empty="No hay movimientos en el periodo."
                columns={[
                    { header: 'Cuenta', cell: (c) => <span className="font-mono">{c.numero}</span> },
                    { header: 'Nombre', cell: (c) => c.nombre },
                    { header: 'Cargos', align: 'right', cell: (c) => <Money value={c.cargosPeriodo} /> },
                    { header: 'Abonos', align: 'right', cell: (c) => <Money value={c.abonosPeriodo} /> },
                    { header: 'Saldo', align: 'right', cell: (c) => <Money value={c.saldo} className="font-medium" /> },
                ]}
                footer={
                    <tr>
                        <td className="px-4 py-3" colSpan={2}>
                            Totales
                        </td>
                        <td className="px-4 py-3 text-right"><Money value={reporte.totales.cargosPeriodo} /></td>
                        <td className="px-4 py-3 text-right"><Money value={reporte.totales.abonosPeriodo} /></td>
                        <td className="px-4 py-3 text-right"><Money value={reporte.totales.saldo} /></td>
                    </tr>
                }
            />
        </>
    );
}
