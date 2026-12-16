import { usePage } from '@inertiajs/react';
import { Menu } from 'lucide-react';
import { useState, type ReactNode } from 'react';
import { Button, Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle, SheetTrigger } from '@/components/atoms';
import { FlashToaster, ThemeSwitcher } from '@/components/molecules';
import { CompanySwitcher, Sidebar } from '@/components/organisms';
import type { SharedProps } from '@/types';

/** Authenticated shell: sidebar (a sheet on small screens), top bar and notifications. */
export function AppLayout({ children }: { children: ReactNode }) {
    const { auth } = usePage<SharedProps>().props;
    const [open, setOpen] = useState(false);

    return (
        <div className="min-h-full lg:pl-64">
            <aside className="fixed inset-y-0 left-0 z-40 hidden w-64 lg:block">
                <Sidebar />
            </aside>

            <header className="sticky top-0 z-20 flex h-16 items-center gap-3 border-b bg-card/80 px-4 backdrop-blur sm:px-6">
                <Sheet open={open} onOpenChange={setOpen}>
                    <SheetTrigger asChild>
                        <Button variant="ghost" size="icon" className="lg:hidden" aria-label="Abrir menú">
                            <Menu />
                        </Button>
                    </SheetTrigger>
                    <SheetContent side="left" showCloseButton={false} className="w-64 gap-0 border-0 p-0">
                        <SheetHeader className="sr-only">
                            <SheetTitle>Menú</SheetTitle>
                            <SheetDescription>Secciones de la aplicación</SheetDescription>
                        </SheetHeader>
                        <Sidebar onNavigate={() => setOpen(false)} />
                    </SheetContent>
                </Sheet>
                <CompanySwitcher />
                <div className="ml-auto flex min-w-0 items-center gap-3">
                    <span className="hidden truncate text-sm text-muted-foreground md:block">{auth.user?.email}</span>
                    <ThemeSwitcher />
                </div>
            </header>

            <main className="mx-auto max-w-7xl px-4 py-8 sm:px-6">{children}</main>
            <FlashToaster />
        </div>
    );
}
