import { usePage } from '@inertiajs/react';
import { useEffect } from 'react';
import { toast } from 'sonner';
import { Toaster } from '@/components/atoms';
import type { SharedProps } from '@/types';

/** Shows the server's flash messages as toasts. An error stays until it is closed or the next visit. */
export function FlashToaster() {
    const { flash } = usePage<SharedProps>().props;

    useEffect(() => {
        if (flash?.success) toast.success(flash.success);
        if (!flash?.error) return;

        const id = toast.error(flash.error, { duration: Infinity });
        return () => void toast.dismiss(id);
    }, [flash]);

    return <Toaster position="top-right" richColors closeButton containerAriaLabel="Notificaciones" />;
}
