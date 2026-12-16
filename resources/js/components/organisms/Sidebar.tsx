import { Link, usePage } from '@inertiajs/react';
import { cn } from 'cn';
import { BarChart3, BookOpen, Building2, FileText, LayoutDashboard, ListTree, LogOut, UserCog, Users, type LucideIcon } from 'lucide-react';
import { useEmpresaActiva } from '@/hooks/useEmpresaActiva';
import { routes } from '@/lib/routes';
import type { SharedProps } from '@/types';

interface NavItem {
    label: string;
    href: string;
    icon: LucideIcon;
    /** Highlight only on these URL patterns (defaults to the href prefix). */
    match?: RegExp;
}

function useNavigation(): { general: NavItem[]; empresa: NavItem[] } {
    const { activa } = useEmpresaActiva();
    const { auth } = usePage<SharedProps>().props;

    return {
        general: [
            { label: 'Inicio', href: routes.dashboard(), icon: LayoutDashboard },
            { label: 'Empresas', href: routes.empresas.index(), icon: Building2, match: /^\/empresas(\/create|\/\d+\/edit)?(\?|$)/ },
            ...(auth.user?.superAdmin ? [{ label: 'Usuarios', href: routes.usuarios.index(), icon: UserCog }] : []),
        ],
        empresa: activa
            ? [
                  { label: 'Catálogo de cuentas', href: routes.cuentas.index(activa.id), icon: ListTree },
                  { label: 'Tipos de póliza', href: routes.tiposPolizas.index(activa.id), icon: BookOpen },
                  { label: 'Pólizas', href: routes.polizas.index(activa.id), icon: FileText },
                  { label: 'Reportes', href: routes.reportes.index(activa.id), icon: BarChart3 },
                  ...(activa.rol === 'propietario' ? [{ label: 'Accesos', href: routes.accesos.index(activa.id), icon: Users }] : []),
              ]
            : [],
    };
}

function NavLink({ item, active, onNavigate }: { item: NavItem; active: boolean; onNavigate?: () => void }) {
    const Icon = item.icon;
    return (
        <Link
            href={item.href}
            onClick={onNavigate}
            aria-current={active ? 'page' : undefined}
            className={cn(
                'flex items-center gap-3 rounded-lg px-3 py-2 text-sm transition',
                active
                    ? 'bg-sidebar-accent font-medium text-sidebar-accent-foreground'
                    : 'text-sidebar-foreground hover:bg-sidebar-accent/60 hover:text-sidebar-accent-foreground',
            )}
        >
            <Icon className="size-4" aria-hidden /> {item.label}
        </Link>
    );
}

export function Sidebar({ onNavigate }: { onNavigate?: () => void }) {
    const { url, props } = usePage<{ appName: string }>();
    const { activa } = useEmpresaActiva();
    const nav = useNavigation();
    const isActive = ({ href, match }: NavItem) =>
        match ? match.test(url) : url === href || url.startsWith(`${href}/`) || url.startsWith(`${href}?`);

    return (
        <nav className="flex h-full flex-col gap-6 border-r border-sidebar-border bg-sidebar p-4" aria-label="Navegación principal">
            <Link href={routes.dashboard()} className="px-3 text-lg font-bold tracking-tight text-sidebar-accent-foreground">
                {props.appName}
            </Link>

            <ul className="space-y-1">
                {nav.general.map((item) => (
                    <li key={item.href}>
                        <NavLink item={item} active={isActive(item)} onNavigate={onNavigate} />
                    </li>
                ))}
            </ul>

            {activa && (
                <div>
                    <p className="mb-2 truncate px-3 text-xs font-semibold uppercase tracking-wider text-sidebar-muted">{activa.nombre}</p>
                    <ul className="space-y-1">
                        {nav.empresa.map((item) => (
                            <li key={item.href}>
                                <NavLink item={item} active={isActive(item)} onNavigate={onNavigate} />
                            </li>
                        ))}
                    </ul>
                </div>
            )}

            <Link
                href={routes.logout()}
                method="post"
                as="button"
                className="mt-auto flex items-center gap-3 rounded-lg px-3 py-2 text-sm text-destructive hover:bg-destructive/10"
            >
                <LogOut className="size-4" aria-hidden /> Cerrar sesión
            </Link>
        </nav>
    );
}
