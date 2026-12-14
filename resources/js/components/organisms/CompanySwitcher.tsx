import { router, usePage } from '@inertiajs/react';
import { Building2 } from 'lucide-react';
import { Select } from '@/components/atoms';
import { useEmpresaActiva } from '@/hooks/useEmpresaActiva';
import { routes } from '@/lib/routes';

/** Switches the active company, keeping the current section when possible. */
export function CompanySwitcher() {
    const { url } = usePage();
    const { activa, empresas, recordar } = useEmpresaActiva();

    if (empresas.length === 0) return null;

    const onChange = (id: number) => {
        recordar(id);
        const section = url.match(/^\/empresas\/\d+\/([a-z-]+)/)?.[1];
        router.visit(section ? `/empresas/${id}/${section}` : routes.cuentas.index(id));
    };

    return (
        <label className="flex items-center gap-2 text-sm text-slate-600">
            <Building2 className="size-4" aria-hidden />
            <span className="sr-only">Empresa activa</span>
            <Select
                className="w-56"
                value={activa?.id ?? ''}
                onChange={(e) => onChange(Number(e.target.value))}
                options={empresas.map((e) => ({ value: e.id, label: e.nombre }))}
            />
        </label>
    );
}
