import { Trash2 } from 'lucide-react';
import { ConfirmButton } from './ConfirmButton';

interface DeleteButtonProps {
    url: string;
    /** Shown in the confirmation, e.g. "la cuenta 1101 Caja". */
    subject: string;
}

/** Deletes a record after confirmation. */
export function DeleteButton({ url, subject }: DeleteButtonProps) {
    return (
        <ConfirmButton
            url={url}
            label={`Eliminar ${subject}`}
            icon={<Trash2 />}
            question={`¿Eliminar ${subject}?`}
            consequence="Esta acción no se puede deshacer."
            confirmLabel="Eliminar"
        />
    );
}
