import { usePage } from '@inertiajs/react';
import type { SharedProps } from '@/types';

/** What the signed-in user may do in a company. Only hides actions: the server checks every request. */
export function usePermisos() {
    const { empresasDisponibles = [] } = usePage<SharedProps>().props;
    const rol = (empresaId: number) => empresasDisponibles.find((e) => e.id === empresaId)?.rol ?? null;

    return {
        rol,
        /** Change accounts, entry types and entries. */
        puedeEditar: (empresaId: number) => ['propietario', 'contador'].includes(rol(empresaId) ?? ''),
        /** Edit or delete the company and manage its accesses. */
        puedeAdministrar: (empresaId: number) => rol(empresaId) === 'propietario',
    };
}
