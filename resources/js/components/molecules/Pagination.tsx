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
    const [path, query] = usePage().url.split('?');
    const { page, size, total, lastPage } = result;

    if (lastPage <= 1) return null;

    const pages = visiblePages(page, lastPage);
    /** Keeps the other parameters, such as a search. */
    const href = (n: number) => {
        const params = new URLSearchParams(query);
        params.set('page', String(n));
        return `${path}?${params}`;
    };

    return (
        <nav className="flex flex-wrap items-center justify-between gap-2 border-t px-4 py-3 text-sm" aria-label="Paginación">
            <span className="text-muted-foreground">
                {page <= lastPage ? `${(page - 1) * size + 1}–${Math.min(page * size, total)} de ${total}` : `${total} en total`}
            </span>
            <div className="flex flex-wrap items-center gap-1">
                {page > 1 && (
                    <ButtonLink href={href(page - 1)} variant="outline" size="sm" preserveScroll>
                        <ChevronLeft aria-hidden /> Anterior
                    </ButtonLink>
                )}
                {pages.map((n, i) => (
                    <Fragment key={n}>
                        {i > 0 && n - pages[i - 1] > 1 && <span className="px-1 text-muted-foreground">…</span>}
                        <ButtonLink
                            href={href(n)}
                            variant={n === page ? 'default' : 'ghost'}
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
                    <ButtonLink href={href(page + 1)} variant="outline" size="sm" preserveScroll>
                        Siguiente <ChevronRight aria-hidden />
                    </ButtonLink>
                )}
            </div>
        </nav>
    );
}
