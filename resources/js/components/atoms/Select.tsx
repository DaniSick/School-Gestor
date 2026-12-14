import type { SelectHTMLAttributes } from 'react';
import { controlClasses } from './Input';

export interface SelectOption {
    value: string | number;
    label: string;
}

interface SelectProps extends SelectHTMLAttributes<HTMLSelectElement> {
    options: SelectOption[];
    placeholder?: string;
    invalid?: boolean;
}

export function Select({ options, placeholder, invalid, className, ...rest }: SelectProps) {
    return (
        <select aria-invalid={invalid || undefined} className={controlClasses(invalid, className)} {...rest}>
            {placeholder !== undefined && <option value="">{placeholder}</option>}
            {options.map((o) => (
                <option key={o.value} value={o.value}>
                    {o.label}
                </option>
            ))}
        </select>
    );
}
