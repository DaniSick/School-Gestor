import { Link } from '@inertiajs/react';
import { cn } from '@/lib/cn';
import type { Paginated } from '@/types';

/** Laravel sends "&laquo; Previous" / "Next &raquo;"; decode without rendering HTML. */
const label = (raw: string) =>
    raw.replace('&laquo;', '«').replace('&raquo;', '»').replace('Previous', 'Anterior').replace('Next', 'Siguiente');

export function Pagination<T>({ page }: { page: Paginated<T> }) {
    if (page.last_page <= 1) return null;

    return (
        <nav className="flex flex-wrap items-center justify-between gap-2 border-t border-slate-200 px-4 py-3 text-sm" aria-label="Paginación">
            <span className="text-slate-500">
                {page.from}–{page.to} de {page.total}
            </span>
            <div className="flex gap-1">
                {page.links.map((link, i) =>
                    link.url ? (
                        <Link
                            key={i}
                            href={link.url}
                            preserveScroll
                            className={cn('rounded-md px-3 py-1', link.active ? 'bg-brand-600 text-white' : 'text-slate-600 hover:bg-slate-100')}
                        >
                            {label(link.label)}
                        </Link>
                    ) : (
                        <span key={i} className="px-3 py-1 text-slate-300">
                            {label(link.label)}
                        </span>
                    ),
                )}
            </div>
        </nav>
    );
}
