import { cloneElement, isValidElement, useId, type ReactElement } from 'react';
import { Label } from '@/components/atoms';

interface FormFieldProps {
    label: string;
    error?: string;
    hint?: string;
    className?: string;
    /** A single form control; it receives id, aria-invalid and aria-describedby. */
    children: ReactElement<Record<string, unknown>>;
}

/** Label + control + validation message, wired for accessibility. */
export function FormField({ label, error, hint, className, children }: FormFieldProps) {
    const id = useId();
    const describedBy = error ? `${id}-error` : hint ? `${id}-hint` : undefined;

    const control = isValidElement(children)
        ? cloneElement(children, { id, 'aria-invalid': error ? true : undefined, 'aria-describedby': describedBy })
        : children;

    return (
        <div className={className}>
            <Label htmlFor={id} className="mb-1.5">{label}</Label>
            {control}
            {error ? (
                <p id={`${id}-error`} className="mt-1 text-sm text-destructive">
                    {error}
                </p>
            ) : (
                hint && (
                    <p id={`${id}-hint`} className="mt-1 text-xs text-muted-foreground">
                        {hint}
                    </p>
                )
            )}
        </div>
    );
}
