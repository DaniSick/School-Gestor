import { Head, usePage } from '@inertiajs/react';
import { Building2, FileText, ListTree, type LucideIcon } from 'lucide-react';
import { Card } from '@/components/atoms';
import { PageHeader } from '@/components/molecules';
import type { SharedProps } from '@/types';

interface Props {
    stats: { empresas: number; cuentas: number; polizas: number };
}

const tiles: { key: keyof Props['stats']; label: string; icon: LucideIcon }[] = [
    { key: 'empresas', label: 'Empresas', icon: Building2 },
    { key: 'cuentas', label: 'Cuentas contables', icon: ListTree },
    { key: 'polizas', label: 'Pólizas registradas', icon: FileText },
];

export default function Dashboard({ stats }: Props) {
    const { auth } = usePage<SharedProps>().props;

    return (
        <>
            <Head title="Inicio" />
            <PageHeader title={`Hola, ${auth.user?.name ?? ''}`} subtitle="Resumen general del sistema contable." />
            <div className="grid gap-4 sm:grid-cols-3">
                {tiles.map(({ key, label, icon: Icon }) => (
                    <Card key={key} className="flex-row items-center gap-4 p-5">
                        <span className="rounded-lg bg-primary/10 p-3 text-primary">
                            <Icon className="size-5" aria-hidden />
                        </span>
                        <div>
                            <p className="text-sm text-muted-foreground">{label}</p>
                            <p className="text-2xl font-semibold tabular-nums text-foreground">{stats[key]}</p>
                        </div>
                    </Card>
                ))}
            </div>
        </>
    );
}
