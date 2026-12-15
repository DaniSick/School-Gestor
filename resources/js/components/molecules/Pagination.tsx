import { usePage } from '@inertiajs/react';
import { ChevronLeft, ChevronRight } from 'lucide-react';
import { Fragment } from 'react';
import { ButtonLink } from '@/components/atoms';
import type { Paginated } from '@/types';

/** Up to five page numbers around the current one, plus the first and the last. */
function visiblePages(page: number, lastPage: number): number[] {
    const around = Array.from({ length: 5 }, (_, i) => page - 2 + i);
    return [...new Set([1, ...around, lastPage])].filter((n) => n >= 1 && n <= lastPage).sort((a, b) => a - b);
}

/** Page navigation over the current URL; hidden when everything fits in one page. */
export function Pagination<T>({ result }: { result: Paginated<T> }) {
    const path = usePage().url.split('?')[0];
    const { page, size, total, lastPage } = result;

    if (lastPage <= 1) return null;

    const pages = visiblePages(page, lastPage);
    const href = (n: number) => `${path}?page=${n}`;

    return (
        <nav className="flex flex-wrap items-center justify-between gap-2 border-t border-slate-200 px-4 py-3 text-sm" aria-label="Paginación">
            <span className="text-slate-500">
                {page <= lastPage ? `${(page - 1) * size + 1}–${Math.min(page * size, total)} de ${total}` : `${total} en total`}
            </span>
            <div className="flex flex-wrap items-center gap-1">
                {page > 1 && (
                    <ButtonLink href={href(page - 1)} variant="secondary" size="sm" preserveScroll>
                        <ChevronLeft className="size-4" aria-hidden /> Anterior
                    </ButtonLink>
                )}
                {pages.map((n, i) => (
                    <Fragment key={n}>
                        {i > 0 && n - pages[i - 1] > 1 && <span className="px-1 text-slate-400">…</span>}
                        <ButtonLink
                            href={href(n)}
                            variant={n === page ? 'primary' : 'ghost'}
                            size="sm"
                            preserveScroll
                            aria-label={`Página ${n}`}
                            aria-current={n === page ? 'page' : undefined}
                        >
                            {n}
                        </ButtonLink>
                    </Fragment>
                ))}
                {page < lastPage && (
                    <ButtonLink href={href(page + 1)} variant="secondary" size="sm" preserveScroll>
                        Siguiente <ChevronRight className="size-4" aria-hidden />
                    </ButtonLink>
                )}
            </div>
        </nav>
    );
}
