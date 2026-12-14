import { Button, ButtonLink } from '@/components/atoms';

interface FormActionsProps {
    cancelHref: string;
    processing: boolean;
    submitLabel?: string;
}

export function FormActions({ cancelHref, processing, submitLabel = 'Guardar' }: FormActionsProps) {
    return (
        <div className="flex justify-end gap-2 border-t border-slate-200 pt-4">
            <ButtonLink href={cancelHref} variant="secondary">
                Cancelar
            </ButtonLink>
            <Button type="submit" loading={processing}>
                {processing ? 'Guardando…' : submitLabel}
            </Button>
        </div>
    );
}
