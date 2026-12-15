import { Head } from '@inertiajs/react';
import { BookOpen, Scale } from 'lucide-react';
import type { ReactNode } from 'react';
import { Card } from '@/components/atoms';
import { PageHeader } from '@/components/molecules';
import { ReportFilters, type ReportFilterValues } from '@/components/organisms';
import { routes } from '@/lib/routes';
import type { EmpresaRef } from '@/types';

function ReportCard({ icon, title, description, children }: { icon: ReactNode; title: string; description: string; children: ReactNode }) {
    return (
        <Card className="gap-0 p-6">
            <div className="mb-4 flex items-center gap-3">
                <span className="rounded-lg bg-primary/10 p-2.5 text-primary">{icon}</span>
                <div>
                    <h2 className="font-semibold text-foreground">{title}</h2>
                    <p className="text-sm text-muted-foreground">{description}</p>
                </div>
            </div>
            {children}
        </Card>
    );
}

export default function ReportesIndex({ empresa, defaults }: { empresa: EmpresaRef; defaults: ReportFilterValues }) {
    return (
        <>
            <Head title="Reportes" />
            <PageHeader title="Reportes" subtitle={`${empresa.nombre} · consulta en pantalla o descarga en PDF.`} />
            <div className="grid gap-6 lg:grid-cols-2">
                <ReportCard icon={<Scale className="size-5" />} title="Balanza de comprobación" description="Cargos y abonos del periodo y saldo por cuenta.">
                    <ReportFilters action={routes.reportes.balanza(empresa.id)} initial={defaults} showEmptyToggle />
                </ReportCard>
                <ReportCard icon={<BookOpen className="size-5" />} title="Libro diario" description="Pólizas del periodo en orden cronológico.">
                    <ReportFilters action={routes.reportes.diario(empresa.id)} initial={defaults} />
                </ReportCard>
            </div>
        </>
    );
}
