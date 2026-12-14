import { Link, usePage } from '@inertiajs/react';
import { BarChart3, BookOpen, Building2, FileText, LayoutDashboard, ListTree, LogOut, type LucideIcon } from 'lucide-react';
import { useEmpresaActiva } from '@/hooks/useEmpresaActiva';
import { cn } from '@/lib/cn';
import { routes } from '@/lib/routes';

interface NavItem {
    label: string;
    href: string;
    icon: LucideIcon;
    /** Highlight only on these URL patterns (defaults to the href prefix). */
    match?: RegExp;
}

function useNavigation(): { general: NavItem[]; empresa: NavItem[] } {
    const { activa } = useEmpresaActiva();

    return {
        general: [
            { label: 'Inicio', href: routes.dashboard(), icon: LayoutDashboard },
            { label: 'Empresas', href: routes.empresas.index(), icon: Building2, match: /^\/empresas(\/create|\/\d+\/edit)?(\?|$)/ },
        ],
        empresa: activa
            ? [
                  { label: 'Catálogo de cuentas', href: routes.cuentas.index(activa.id), icon: ListTree },
                  { label: 'Tipos de póliza', href: routes.tiposPolizas.index(activa.id), icon: BookOpen },
                  { label: 'Pólizas', href: routes.polizas.index(activa.id), icon: FileText },
                  { label: 'Reportes', href: routes.reportes.index(activa.id), icon: BarChart3 },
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
                active ? 'bg-white/10 font-medium text-white' : 'text-slate-300 hover:bg-white/5 hover:text-white',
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
        <nav className="flex h-full flex-col gap-6 bg-sidebar p-4" aria-label="Navegación principal">
            <Link href={routes.dashboard()} className="px-3 text-lg font-bold tracking-tight text-white">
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
                    <p className="mb-2 truncate px-3 text-xs font-semibold uppercase tracking-wider text-slate-500">{activa.nombre}</p>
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
                className="mt-auto flex items-center gap-3 rounded-lg px-3 py-2 text-sm text-red-300 hover:bg-white/5 hover:text-red-200"
            >
                <LogOut className="size-4" aria-hidden /> Cerrar sesión
            </Link>
        </nav>
    );
}
