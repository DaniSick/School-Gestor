import { Button, ButtonLink } from '@/components/atoms';

interface FormActionsProps {
    cancelHref: string;
    processing: boolean;
    submitLabel?: string;
}

export function FormActions({ cancelHref, processing, submitLabel = 'Guardar' }: FormActionsProps) {
    return (
        <div className="flex justify-end gap-2 border-t pt-4">
            <ButtonLink href={cancelHref} variant="outline">
                Cancelar
            </ButtonLink>
            <Button type="submit" disabled={processing}>
                {processing ? 'Guardando…' : submitLabel}
            </Button>
        </div>
    );
}
