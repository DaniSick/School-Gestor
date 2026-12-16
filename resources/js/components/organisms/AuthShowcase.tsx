import { cn } from 'cn';
import { useEffect, useState } from 'react';
import { Badge, BalanceScale, Card, Money } from '@/components/atoms';

export interface SampleEntry {
    concept: string;
    debit: string;
    credit: string;
    amount: number;
}

/** Steps of the scene: empty → debit posted → credit posted → balanced. */
const LAST_STEP = 3;
const STEP_MS = 1000;

function useSteps(): number {
    const [step, setStep] = useState(() => (window.matchMedia('(prefers-reduced-motion: reduce)').matches ? LAST_STEP : 0));

    useEffect(() => {
        if (step === LAST_STEP) return;
        const timer = setTimeout(() => setStep(step + 1), STEP_MS);
        return () => clearTimeout(timer);
    }, [step]);

    return step;
}

function Line({ account, debit, credit, posted }: { account: string; debit?: number; credit?: number; posted: boolean }) {
    return (
        <div
            className={cn(
                'grid grid-cols-[1fr_6.5rem_6.5rem] gap-2 border-b px-5 py-3 transition duration-500 motion-reduce:transition-none',
                !posted && '-translate-x-3 opacity-0',
            )}
        >
            <span className="truncate">{account}</span>
            <span className="text-right">{debit !== undefined && <Money value={debit} />}</span>
            <span className="text-right">{credit !== undefined && <Money value={credit} />}</span>
        </div>
    );
}

/** Plays once how an entry is posted and balances. Decorative: hidden from assistive technology. */
export function AuthShowcase({ entry }: { entry: SampleEntry }) {
    const step = useSteps();
    const debited = step >= 1;
    const credited = step >= 2;

    return (
        <div aria-hidden className="flex w-full max-w-md flex-col items-center gap-8">
            <BalanceScale left={debited} right={credited} className="h-36 lg:h-auto lg:w-full" />

            <Card className="hidden w-full gap-0 overflow-hidden py-0 text-sm shadow-xl lg:flex">
                <div className="flex items-center justify-between gap-3 px-5 py-4">
                    <div className="min-w-0">
                        <p className="text-xs text-muted-foreground">Póliza de ejemplo</p>
                        <p className="truncate font-semibold">{entry.concept}</p>
                    </div>
                    <Badge
                        variant="success"
                        className={cn('transition duration-500 motion-reduce:transition-none', step < LAST_STEP && 'scale-150 opacity-0')}
                    >
                        Cuadrada
                    </Badge>
                </div>
                <div className="grid grid-cols-[1fr_6.5rem_6.5rem] gap-2 border-y bg-muted/50 px-5 py-2 font-medium text-muted-foreground">
                    <span>Cuenta</span>
                    <span className="text-right">Cargo</span>
                    <span className="text-right">Abono</span>
                </div>
                <Line account={entry.debit} debit={entry.amount} posted={debited} />
                <Line account={entry.credit} credit={entry.amount} posted={credited} />
                <div className="grid grid-cols-[1fr_6.5rem_6.5rem] gap-2 bg-muted/50 px-5 py-3 font-semibold">
                    <span>Totales</span>
                    <Money className="text-right" value={debited ? entry.amount : 0} />
                    <Money className="text-right" value={credited ? entry.amount : 0} />
                </div>
            </Card>
        </div>
    );
}
