import { router } from '@inertiajs/react';
import type { ReactNode } from 'react';
import {
    AlertDialog,
    AlertDialogAction,
    AlertDialogCancel,
    AlertDialogContent,
    AlertDialogDescription,
    AlertDialogFooter,
    AlertDialogHeader,
    AlertDialogTitle,
    AlertDialogTrigger,
    Button,
} from '@/components/atoms';

interface ConfirmButtonProps {
    url: string;
    /** Accessible name of the icon button. */
    label: string;
    icon: ReactNode;
    question: string;
    consequence: string;
    confirmLabel: string;
}

/** Icon button that asks for confirmation, then sends a DELETE request through Inertia. */
export function ConfirmButton({ url, label, icon, question, consequence, confirmLabel }: ConfirmButtonProps) {
    return (
        <AlertDialog>
            <AlertDialogTrigger asChild>
                <Button variant="ghost" size="icon-sm" className="text-destructive hover:text-destructive" aria-label={label}>
                    {icon}
                </Button>
            </AlertDialogTrigger>
            <AlertDialogContent>
                <AlertDialogHeader>
                    <AlertDialogTitle>{question}</AlertDialogTitle>
                    <AlertDialogDescription>{consequence}</AlertDialogDescription>
                </AlertDialogHeader>
                <AlertDialogFooter>
                    <AlertDialogCancel>Cancelar</AlertDialogCancel>
                    <AlertDialogAction variant="destructive" onClick={() => router.delete(url, { preserveScroll: true })}>
                        {confirmLabel}
                    </AlertDialogAction>
                </AlertDialogFooter>
            </AlertDialogContent>
        </AlertDialog>
    );
}
