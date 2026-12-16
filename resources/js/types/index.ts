/**
 * Accounting data as answered by the Java core (contracts/ledger-core.openapi.yaml).
 * Money values arrive as decimal strings and dates as YYYY-MM-DD.
 */

export interface User {
    id: number;
    name: string;
    ap1: string;
    email: string;
    superAdmin: boolean;
}

/** A user as the super admin manages it. */
export interface Usuario extends User {
    ap2: string;
    activo: boolean;
}

export type RolEmpresa = 'propietario' | 'contador' | 'consulta';

export interface Acceso {
    usuarioId: number;
    nombre: string;
    email: string;
    activo: boolean;
    rol: RolEmpresa;
}

export interface EmpresaRef {
    id: number;
    nombre: string;
}

/** A company the signed-in user can open, with their role in it. */
export interface EmpresaDisponible extends EmpresaRef {
    rol: RolEmpresa;
}

export interface Empresa extends EmpresaRef {
    razonSocial: string;
    rfc: string;
    direccion: string;
    telefono: string;
    email: string;
    representanteLegal: string;
    fechaCreacion: string;
    estatus: boolean;
}

export type TipoCuenta = 'acumulativa' | 'detalle';

export interface Cuenta {
    id: number;
    parentId: number | null;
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
    descripcion: string | null;
    cargo: string;
    abono: string;
    cuenta: CuentaRef;
}

export interface Poliza {
    id: number;
    descripcion: string;
    fecha: string;
    totalCargos: string;
    totalAbonos: string;
    finalizado: boolean;
    tipo: TipoPoliza;
}

export interface PolizaDetalle extends Poliza {
    lineas: LineaPoliza[];
}

export interface Paginated<T> {
    data: T[];
    page: number;
    size: number;
    total: number;
    lastPage: number;
}

/** Props shared on every page by HandleInertiaRequests. */
export interface SharedProps {
    appName: string;
    auth: { user: User | null };
    flash: { success: string | null; error: string | null };
    empresasDisponibles: EmpresaDisponible[];
    [key: string]: unknown;
}
