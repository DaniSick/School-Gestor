/** Domain models as serialized by the Laravel controllers. Money values arrive as decimal strings. */

export interface User {
    id: number;
    name: string;
    ap1: string;
    email: string;
}

export interface EmpresaRef {
    id: number;
    nombre: string;
}

export interface Empresa extends EmpresaRef {
    razon_social: string;
    rfc: string;
    direccion: string;
    telefono: string;
    email: string;
    representante_legal: string;
    fecha_creacion: string;
    estatus: boolean;
}

export type TipoCuenta = 'acumulativa' | 'detalle';

export interface Cuenta {
    id: number;
    parent_id: number | null;
    numero: string;
    nombre: string;
    tipo: TipoCuenta;
    cargo: string;
    haber: string;
}

export interface CuentaRef {
    id: number;
    numero: string;
    nombre: string;
}

export interface TipoPoliza {
    id: number;
    tipo: string;
    descripcion: string | null;
}

export interface LineaPoliza {
    id: number;
    cuenta_id: number;
    descripcion: string | null;
    cargo: string;
    abono: string;
    cuenta?: CuentaRef;
}

export interface Poliza {
    id: number;
    tipo_poliza_id: number;
    descripcion: string;
    fecha: string;
    total_cargos: string;
    total_abonos: string;
    finalizado: boolean;
    tipo_poliza?: TipoPoliza;
    lineas_polizas?: LineaPoliza[];
}

export interface Paginated<T> {
    data: T[];
    current_page: number;
    last_page: number;
    total: number;
    from: number | null;
    to: number | null;
    links: { url: string | null; label: string; active: boolean }[];
}

/** Props shared on every page by HandleInertiaRequests. */
export interface SharedProps {
    appName: string;
    auth: { user: User | null };
    flash: { success: string | null; error: string | null };
    empresasDisponibles: EmpresaRef[];
    [key: string]: unknown;
}
