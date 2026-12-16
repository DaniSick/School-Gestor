import { usePage } from '@inertiajs/react';
import { cn } from 'cn';
import type { ReactNode } from 'react';
import { FlashToaster, ThemeSwitcher } from '@/components/molecules';
import { AuthShowcase, type SampleEntry } from '@/components/organisms';
import type { SharedProps } from '@/types';

const signIn: SampleEntry = { concept: 'Depósito en el banco', debit: '1102 Bancos', credit: '1101 Caja', amount: 1500.5 };
const signUp: SampleEntry = { concept: 'Cobro a cliente', debit: '1102 Bancos', credit: '1201 Clientes', amount: 8240 };

const SLIDE = 'lg:transition-transform lg:duration-700 lg:ease-[cubic-bezier(0.65,0,0.35,1)] motion-reduce:transition-none';

/**
 * Signed-out shell: form on one side, illustration on the other. It persists between sign-in and sign-up,
 * so going from one to the other slides both halves across. Small screens show the illustration on top.
 */
export function AuthLayout({ children }: { children: ReactNode }) {
    const { component, props } = usePage<SharedProps>();
    const registering = component === 'Auth/Register';

    return (
        <div className="relative flex min-h-full flex-col overflow-x-clip bg-card text-card-foreground lg:grid lg:grid-cols-2">
            <section className={cn('flex flex-1 flex-col lg:relative lg:min-h-dvh', SLIDE, registering && 'lg:translate-x-full')}>
                <header className="absolute inset-x-0 top-0 z-20 flex items-center justify-between px-5 py-4 text-hero-foreground sm:px-8 lg:text-foreground">
                    <p className="text-lg font-bold tracking-tight">{props.appName}</p>
                    <ThemeSwitcher />
                </header>
                <main className="mx-auto flex w-full max-w-md flex-1 flex-col justify-center px-5 py-10 sm:px-8 lg:max-w-lg lg:py-20">{children}</main>
            </section>

            <div
                className={cn(
                    'order-first flex justify-center bg-gradient-to-br from-hero-from to-hero-to text-hero-foreground lg:sticky lg:top-0 lg:z-10 lg:order-none lg:h-dvh',
                    SLIDE,
                    registering && 'lg:-translate-x-full',
                )}
            >
                <div className="flex w-full items-center justify-center bg-ledger px-8 pt-16 pb-6 lg:py-8">
                    <AuthShowcase key={component} entry={registering ? signUp : signIn} />
                </div>
            </div>
            <FlashToaster />
        </div>
    );
}
