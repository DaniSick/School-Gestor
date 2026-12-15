import { cn } from 'cn';
import { money } from '@/lib/format';

/** Tabular currency amount. Zero values are muted. */
export function Money({ value, className }: { value: string | number | null | undefined; className?: string }) {
    const isZero = Number(value ?? 0) === 0;
    return <span className={cn('tabular-nums', isZero && 'text-muted-foreground', className)}>{money(value)}</span>;
}
