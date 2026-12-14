import { usePage } from '@inertiajs/react';
import type { ReactNode } from 'react';
import { Card } from '@/components/atoms';
import { FlashMessages } from '@/components/molecules';
import type { SharedProps } from '@/types';

export function AuthLayout({ children }: { children: ReactNode }) {
    const { appName } = usePage<SharedProps>().props;

    return (
        <div className="flex min-h-full items-center justify-center bg-gradient-to-br from-sidebar to-brand-700 px-4 py-12">
            <div className="w-full max-w-md">
                <p className="mb-6 text-center text-3xl font-bold tracking-tight text-white">{appName}</p>
                <Card className="p-8">
                    <FlashMessages />
                    {children}
                </Card>
            </div>
        </div>
    );
}
