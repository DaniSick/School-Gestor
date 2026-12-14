import type { InputHTMLAttributes } from 'react';

interface CheckboxProps extends Omit<InputHTMLAttributes<HTMLInputElement>, 'type'> {
    label: string;
}

export function Checkbox({ label, id, ...rest }: CheckboxProps) {
    return (
        <label htmlFor={id} className="inline-flex cursor-pointer items-center gap-2 text-sm text-slate-700">
            <input id={id} type="checkbox" className="size-4 rounded border-slate-300 accent-brand-600" {...rest} />
            {label}
        </label>
    );
}
