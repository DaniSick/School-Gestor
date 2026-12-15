import { useId } from 'react';
import { Checkbox, Label } from '@/components/atoms';

interface CheckboxFieldProps {
    label: string;
    checked: boolean;
    onChange: (checked: boolean) => void;
}

export function CheckboxField({ label, checked, onChange }: CheckboxFieldProps) {
    const id = useId();
    return (
        <div className="flex items-center gap-2">
            <Checkbox id={id} checked={checked} onCheckedChange={(next) => onChange(next === true)} />
            <Label htmlFor={id} className="font-normal">
                {label}
            </Label>
        </div>
    );
}
