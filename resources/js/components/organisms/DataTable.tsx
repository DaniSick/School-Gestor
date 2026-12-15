import type { ReactNode } from 'react';
import { cn } from 'cn';
import { Card, Table, TableBody, TableCell, TableFooter, TableHead, TableHeader, TableRow } from '@/components/atoms';
import { EmptyState } from '@/components/molecules';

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
        <Card className="gap-0 overflow-hidden py-0">
            {rows.length === 0 ? (
                <EmptyState title={empty} action={emptyAction} />
            ) : (
                <Table>
                    <TableHeader className="bg-muted/50">
                        <TableRow>
                            {columns.map((c) => (
                                <TableHead key={c.header} scope="col" className={cn('px-4', alignClass[c.align ?? 'left'])}>
                                    {c.header}
                                </TableHead>
                            ))}
                        </TableRow>
                    </TableHeader>
                    <TableBody>
                        {rows.map((row) => (
                            <TableRow key={rowKey(row)}>
                                {columns.map((c) => (
                                    <TableCell key={c.header} className={cn('px-4', alignClass[c.align ?? 'left'], c.className)}>
                                        {c.cell(row)}
                                    </TableCell>
                                ))}
                            </TableRow>
                        ))}
                    </TableBody>
                    {footer && <TableFooter>{footer}</TableFooter>}
                </Table>
            )}
            {after}
        </Card>
    );
}
