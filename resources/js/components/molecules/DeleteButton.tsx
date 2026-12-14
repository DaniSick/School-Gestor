import { router } from '@inertiajs/react';
import { Trash2 } from 'lucide-react';
import { Button } from '@/components/atoms';

interface DeleteButtonProps {
    url: string;
    /** Shown in the confirmation dialog, e.g. "la cuenta 1101 Caja". */
    subject: string;
    label?: string;
}

/** Confirms, then sends a DELETE request through Inertia. */
export function DeleteButton({ url, subject, label = 'Eliminar' }: DeleteButtonProps) {
    const onClick = () => {
        if (window.confirm(`¿Eliminar ${subject}? Esta acción no se puede deshacer.`)) {
            router.delete(url, { preserveScroll: true });
        }
    };

    return (
        <Button variant="ghost" size="sm" onClick={onClick} className="text-red-600 hover:bg-red-50" aria-label={`Eliminar ${subject}`}>
            <Trash2 className="size-4" /> <span className="sr-only sm:not-sr-only">{label}</span>
        </Button>
    );
}
