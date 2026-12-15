import type { ComponentProps } from 'react';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/atoms';

export interface Option {
    value: string;
    label: string;
}

interface OptionSelectProps extends Omit<ComponentProps<typeof SelectTrigger>, 'value' | 'onChange' | 'children'> {
    value: string;
    onChange: (value: string) => void;
    options: Option[];
    placeholder?: string;
}

/** Select for short, fixed lists. For long or growing lists use Combobox. */
export function OptionSelect({ value, onChange, options, placeholder, className = 'w-full', ...trigger }: OptionSelectProps) {
    return (
        <Select value={value} onValueChange={onChange}>
            <SelectTrigger className={className} {...trigger}>
                <SelectValue placeholder={placeholder} />
            </SelectTrigger>
            <SelectContent position="popper">
                {options.map((o) => (
                    <SelectItem key={o.value} value={o.value}>
                        {o.label}
                    </SelectItem>
                ))}
            </SelectContent>
        </Select>
    );
}
