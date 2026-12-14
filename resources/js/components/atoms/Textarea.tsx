import type { TextareaHTMLAttributes } from 'react';
import { controlClasses } from './Input';

interface TextareaProps extends TextareaHTMLAttributes<HTMLTextAreaElement> {
    invalid?: boolean;
}

export function Textarea({ invalid, className, rows = 3, ...rest }: TextareaProps) {
    return <textarea rows={rows} aria-invalid={invalid || undefined} className={controlClasses(invalid, className)} {...rest} />;
}
