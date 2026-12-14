import { cloneElement, isValidElement, useId, type ReactElement } from 'react';
import { Label } from '@/components/atoms';

interface FormFieldProps {
    label: string;
    error?: string;
    hint?: string;
    className?: string;
    /** A single form control; it receives id, invalid and aria-describedby. */
    children: ReactElement<Record<string, unknown>>;
}

/** Label + control + validation message, wired for accessibility. */
export function FormField({ label, error, hint, className, children }: FormFieldProps) {
    const id = useId();
    const describedBy = error ? `${id}-error` : hint ? `${id}-hint` : undefined;

    const control = isValidElement(children)
        ? cloneElement(children, { id, invalid: Boolean(error), 'aria-describedby': describedBy })
        : children;

    return (
        <div className={className}>
            <Label htmlFor={id}>{label}</Label>
            {control}
            {error ? (
                <p id={`${id}-error`} className="mt-1 text-sm text-red-600">
                    {error}
                </p>
            ) : (
                hint && (
                    <p id={`${id}-hint`} className="mt-1 text-xs text-slate-500">
                        {hint}
                    </p>
                )
            )}
        </div>
    );
}
