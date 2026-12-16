import { usePage } from '@inertiajs/react';
import type { ReactNode } from 'react';
import { Card } from '@/components/atoms';
import { FlashToaster, ThemeSwitcher } from '@/components/molecules';
import type { SharedProps } from '@/types';

export function AuthLayout({ children }: { children: ReactNode }) {
    const { appName } = usePage<SharedProps>().props;

    return (
        <div className="relative flex min-h-full items-center justify-center bg-gradient-to-br from-hero-from to-hero-to px-4 py-16 text-hero-foreground">
            <div className="absolute top-4 right-4">
                <ThemeSwitcher />
            </div>
            <div className="w-full max-w-md">
                <p className="mb-6 text-center text-3xl font-bold tracking-tight">{appName}</p>
                <Card className="gap-0 p-8">
                    {children}
                </Card>
            </div>
            <FlashToaster />
        </div>
    );
}
