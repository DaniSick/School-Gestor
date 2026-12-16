import { router, usePage } from '@inertiajs/react';
import { Combobox } from '@/components/molecules';
import { useEmpresaActiva } from '@/hooks/useEmpresaActiva';
import { routes } from '@/lib/routes';

/** Switches the active company, keeping the current section when possible. */
export function CompanySwitcher() {
    const { url } = usePage();
    const { activa, empresas, recordar } = useEmpresaActiva();

    if (empresas.length === 0) return null;

    const onChange = (value: string) => {
        const id = Number(value);
        recordar(id);
        const section = url.match(/^\/empresas\/\d+\/([a-z-]+)/)?.[1];
        router.visit(section && section !== 'edit' ? `/empresas/${id}/${section}` : routes.cuentas.index(id));
    };

    return (
        <Combobox
            aria-label="Empresa activa"
            className="w-64 min-w-0 shrink"
            searchPlaceholder="Buscar empresa…"
            value={activa ? String(activa.id) : ''}
            onChange={onChange}
            options={empresas.map((e) => ({ value: String(e.id), label: e.nombre }))}
        />
    );
}
