/**
 * Typed URL builders mirroring routes/web.php — the only place URLs are spelled out.
 */
type Id = number | string;

const empresa = (e: Id) => `/empresas/${e}`;

export const routes = {
    dashboard: () => '/dashboard',
    login: () => '/login',
    register: () => '/register',
    logout: () => '/logout',
    usuarios: {
        index: () => '/usuarios',
        create: () => '/usuarios/create',
        show: (id: Id) => `/usuarios/${id}`,
        edit: (id: Id) => `/usuarios/${id}/edit`,
    },
    accesos: {
        index: (e: Id) => `${empresa(e)}/accesos`,
        show: (e: Id, usuario: Id) => `${empresa(e)}/accesos/${usuario}`,
    },
    empresas: {
        index: () => '/empresas',
        create: () => '/empresas/create',
        show: (e: Id) => empresa(e),
        edit: (e: Id) => `${empresa(e)}/edit`,
    },
    cuentas: {
        index: (e: Id) => `${empresa(e)}/cuentas`,
        create: (e: Id) => `${empresa(e)}/cuentas/create`,
        show: (e: Id, c: Id) => `${empresa(e)}/cuentas/${c}`,
        edit: (e: Id, c: Id) => `${empresa(e)}/cuentas/${c}/edit`,
    },
    tiposPolizas: {
        index: (e: Id) => `${empresa(e)}/tipos-polizas`,
        create: (e: Id) => `${empresa(e)}/tipos-polizas/create`,
        show: (e: Id, t: Id) => `${empresa(e)}/tipos-polizas/${t}`,
        edit: (e: Id, t: Id) => `${empresa(e)}/tipos-polizas/${t}/edit`,
    },
    polizas: {
        index: (e: Id) => `${empresa(e)}/polizas`,
        create: (e: Id) => `${empresa(e)}/polizas/create`,
        show: (e: Id, p: Id) => `${empresa(e)}/polizas/${p}`,
        edit: (e: Id, p: Id) => `${empresa(e)}/polizas/${p}/edit`,
    },
    reportes: {
        index: (e: Id) => `${empresa(e)}/reportes`,
        balanza: (e: Id) => `${empresa(e)}/reportes/balanza`,
        diario: (e: Id) => `${empresa(e)}/reportes/diario`,
        pdf: (e: Id, reporte: 'balanza' | 'diario', query: Record<string, string>) =>
            `${empresa(e)}/reportes/${reporte}.pdf?${new URLSearchParams(query)}`,
    },
} as const;
