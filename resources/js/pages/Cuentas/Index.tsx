import { Head } from '@inertiajs/react';
import { Plus } from 'lucide-react';
import { ButtonLink } from '@/components/atoms';
import { PageHeader } from '@/components/molecules';
import { AccountTree } from '@/components/organisms';
import { usePermisos } from '@/hooks/usePermisos';
import { routes } from '@/lib/routes';
import type { Cuenta, EmpresaRef } from '@/types';

export default function CuentasIndex({ empresa, cuentas }: { empresa: EmpresaRef; cuentas: Cuenta[] }) {
    const editable = usePermisos().puedeEditar(empresa.id);

    return (
        <>
            <Head title="Catálogo de cuentas" />
            <PageHeader
                title="Catálogo de cuentas"
                subtitle={`${empresa.nombre} · los saldos de las cuentas acumulativas incluyen sus subcuentas.`}
                actions={
                    editable && (
                        <ButtonLink href={routes.cuentas.create(empresa.id)}>
                            <Plus className="size-4" /> Nueva cuenta
                        </ButtonLink>
                    )
                }
            />
            <AccountTree cuentas={cuentas} empresaId={empresa.id} editable={editable} />
        </>
    );
}
