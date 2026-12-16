import type { RolEmpresa } from '@/types';

/** Company roles, from most to least access. The server enforces them; here they decide what is shown. */
export const rolesEmpresa: { value: RolEmpresa; label: string; description: string }[] = [
    { value: 'propietario', label: 'Propietario', description: 'Todo, incluso editar o eliminar la empresa y dar acceso a otras personas.' },
    { value: 'contador', label: 'Contador', description: 'Registra y edita cuentas, tipos de póliza y pólizas, y consulta reportes.' },
    { value: 'consulta', label: 'Consulta', description: 'Solo ve cuentas, pólizas y reportes.' },
];

export const rolLabel = (rol: RolEmpresa): string => rolesEmpresa.find((r) => r.value === rol)?.label ?? rol;
