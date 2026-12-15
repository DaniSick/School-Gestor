import { cn } from 'cn';
import { Check, ChevronsUpDown } from 'lucide-react';
import { useState, type ComponentProps } from 'react';
import {
    Button,
    Command,
    CommandEmpty,
    CommandGroup,
    CommandInput,
    CommandItem,
    CommandList,
    Popover,
    PopoverContent,
    PopoverTrigger,
} from '@/components/atoms';
import type { Option } from './OptionSelect';

interface ComboboxProps extends Omit<ComponentProps<typeof Button>, 'value' | 'onChange' | 'children'> {
    value: string;
    onChange: (value: string) => void;
    options: Option[];
    placeholder?: string;
    searchPlaceholder?: string;
    /** Text of an extra first option that clears the value. */
    emptyOption?: string;
}

/** Searchable select for lists that can grow, such as accounts or companies. */
export function Combobox({
    value,
    onChange,
    options,
    placeholder = 'Selecciona…',
    searchPlaceholder = 'Buscar…',
    emptyOption,
    className,
    ...trigger
}: ComboboxProps) {
    const [open, setOpen] = useState(false);
    const selected = options.find((o) => o.value === value);

    const choose = (next: string) => {
        onChange(next);
        setOpen(false);
    };

    return (
        <Popover open={open} onOpenChange={setOpen}>
            <PopoverTrigger asChild>
                <Button
                    type="button"
                    variant="outline"
                    role="combobox"
                    aria-expanded={open}
                    className={cn('w-full justify-between border-input bg-transparent font-normal', !selected && 'text-muted-foreground', className)}
                    {...trigger}
                >
                    <span className="truncate">{selected?.label ?? emptyOption ?? placeholder}</span>
                    <ChevronsUpDown className="opacity-50" aria-hidden />
                </Button>
            </PopoverTrigger>
            <PopoverContent className="w-(--radix-popover-trigger-width) min-w-64 p-0" align="start">
                <Command>
                    <CommandInput placeholder={searchPlaceholder} />
                    <CommandList>
                        <CommandEmpty>Sin resultados.</CommandEmpty>
                        <CommandGroup>
                            {emptyOption && <CommandItem onSelect={() => choose('')}>{emptyOption}</CommandItem>}
                            {options.map((o) => (
                                <CommandItem key={o.value} value={o.label} onSelect={() => choose(o.value)}>
                                    <span className="truncate">{o.label}</span>
                                    <Check className={cn('ml-auto', o.value !== value && 'invisible')} aria-hidden />
                                </CommandItem>
                            ))}
                        </CommandGroup>
                    </CommandList>
                </Command>
            </PopoverContent>
        </Popover>
    );
}
