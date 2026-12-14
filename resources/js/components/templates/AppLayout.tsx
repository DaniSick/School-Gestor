import { usePage } from '@inertiajs/react';
import { Menu, X } from 'lucide-react';
import { useState, type ReactNode } from 'react';
import { FlashMessages } from '@/components/molecules';
import { CompanySwitcher, Sidebar } from '@/components/organisms';
import { cn } from '@/lib/cn';
import type { SharedProps } from '@/types';

/** Authenticated shell: sidebar (drawer on mobile), top bar, flash messages. */
export function AppLayout({ children }: { children: ReactNode }) {
    const { auth } = usePage<SharedProps>().props;
    const [open, setOpen] = useState(false);

    return (
        <div className="min-h-full lg:pl-64">
            <aside className={cn('fixed inset-y-0 left-0 z-40 w-64 transition-transform lg:translate-x-0', open ? 'translate-x-0' : '-translate-x-full')}>
                <Sidebar onNavigate={() => setOpen(false)} />
            </aside>
            {open && <div className="fixed inset-0 z-30 bg-slate-900/40 lg:hidden" onClick={() => setOpen(false)} aria-hidden />}

            <header className="sticky top-0 z-20 flex h-16 items-center gap-4 border-b border-slate-200 bg-white/80 px-4 backdrop-blur sm:px-6">
                <button type="button" className="rounded-lg p-2 text-slate-600 hover:bg-slate-100 lg:hidden" onClick={() => setOpen(!open)} aria-label="Abrir menú">
                    {open ? <X className="size-5" /> : <Menu className="size-5" />}
                </button>
                <CompanySwitcher />
                <span className="ml-auto hidden text-sm text-slate-500 sm:block">{auth.user?.email}</span>
            </header>

            <main className="mx-auto max-w-7xl px-4 py-8 sm:px-6">
                <FlashMessages />
                {children}
            </main>
        </div>
    );
}
