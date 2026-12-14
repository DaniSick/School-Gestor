import type { ReactNode } from 'react';
import { Card } from '@/components/atoms';
import { EmptyState } from '@/components/molecules';
import { cn } from '@/lib/cn';

export interface Column<T> {
    header: string;
    cell: (row: T) => ReactNode;
    align?: 'left' | 'right' | 'center';
    className?: string;
}

interface DataTableProps<T> {
    rows: T[];
    columns: Column<T>[];
    rowKey: (row: T) => string | number;
    empty: string;
    emptyAction?: ReactNode;
    footer?: ReactNode;
    /** Rendered after the table body, inside the card (e.g. pagination). */
    after?: ReactNode;
}

const alignClass = { left: 'text-left', right: 'text-right', center: 'text-center' } as const;

/** Generic, column-driven table used by every listing page. */
export function DataTable<T>({ rows, columns, rowKey, empty, emptyAction, footer, after }: DataTableProps<T>) {
    return (
        <Card className="overflow-hidden">
            {rows.length === 0 ? (
                <EmptyState title={empty} action={emptyAction} />
            ) : (
                <div className="overflow-x-auto">
                    <table className="min-w-full divide-y divide-slate-200 text-sm">
                        <thead className="bg-slate-50">
                            <tr>
                                {columns.map((c) => (
                                    <th key={c.header} scope="col" className={cn('px-4 py-3 font-semibold text-slate-600', alignClass[c.align ?? 'left'])}>
                                        {c.header}
                                    </th>
                                ))}
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-slate-100">
                            {rows.map((row) => (
                                <tr key={rowKey(row)} className="hover:bg-slate-50/60">
                                    {columns.map((c) => (
                                        <td key={c.header} className={cn('px-4 py-3', alignClass[c.align ?? 'left'], c.className)}>
                                            {c.cell(row)}
                                        </td>
                                    ))}
                                </tr>
                            ))}
                        </tbody>
                        {footer && <tfoot className="bg-slate-50 font-semibold">{footer}</tfoot>}
                    </table>
                </div>
            )}
            {after}
        </Card>
    );
}
