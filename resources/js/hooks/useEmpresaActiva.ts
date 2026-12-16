import { usePage } from '@inertiajs/react';
import type { EmpresaDisponible, SharedProps } from '@/types';

const STORAGE_KEY = 'ledgerflow.empresa';

/**
 * Resolves the "active company": the one in the current URL, else the last chosen one,
 * else the first available. Company-scoped navigation is built from it.
 */
export function useEmpresaActiva(): { activa: EmpresaDisponible | null; empresas: EmpresaDisponible[]; recordar: (id: number) => void } {
    const { url, props } = usePage<SharedProps>();
    const empresas = props.empresasDisponibles ?? [];

    const fromUrl = Number(url.match(/^\/empresas\/(\d+)/)?.[1]);
    const stored = typeof window !== 'undefined' ? Number(window.localStorage.getItem(STORAGE_KEY)) : NaN;

    const activa =
        empresas.find((e) => e.id === fromUrl) ?? empresas.find((e) => e.id === stored) ?? empresas[0] ?? null;

    const recordar = (id: number) => window.localStorage.setItem(STORAGE_KEY, String(id));

    return { activa, empresas, recordar };
}
