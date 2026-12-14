import { cn } from '@/lib/cn';
import { money } from '@/lib/format';

/** Right-aligned, tabular currency amount. Zero values are muted. */
export function Money({ value, className }: { value: string | number | null | undefined; className?: string }) {
    const isZero = Number(value ?? 0) === 0;
    return <span className={cn('tabular-nums', isZero && 'text-slate-400', className)}>{money(value)}</span>;
}
