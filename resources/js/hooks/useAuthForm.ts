import { useForm } from '@inertiajs/react';
import type { ChangeEvent, FormEvent } from 'react';

type Values = Record<string, string | boolean>;

/** `''` and `false` as initial values stand for any string or boolean. */
type Widen<T> = { [K in keyof T]: T[K] extends boolean ? boolean : string };

interface AuthFormOptions<T extends Values> {
    /** URL that receives the form. */
    action: string;
    /** Fields emptied after every attempt. */
    secrets: (keyof T & string)[];
    /** Last changes to the data before sending it. */
    transform?: (data: Widen<T>) => object;
}

/** Brief side-to-side movement that points at a rejected form. */
function shake(form: HTMLFormElement) {
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;
    form.animate({ transform: ['none', 'translateX(-8px)', 'translateX(7px)', 'translateX(-4px)', 'none'] }, { duration: 320, easing: 'ease-out' });
}

/** Behavior shared by sign-in and sign-up: binding, sending, clearing passwords and reacting to errors. */
export function useAuthForm<T extends Values>(initial: T, { action, secrets, transform }: AuthFormOptions<T>) {
    const form = useForm<Values>(initial);
    const data = form.data as Widen<T>;
    const errors = form.errors as Partial<Record<keyof T, string>>;

    const set = <K extends keyof T & string>(field: K, value: Widen<T>[K]) => {
        form.setData((current) => ({ ...current, [field]: value }));
        if (errors[field]) form.clearErrors(field);
    };

    /** Props for a text control. */
    const bind = (field: keyof T & string) => ({
        name: field,
        value: String(data[field]),
        onChange: (e: ChangeEvent<HTMLInputElement>) => set(field, e.target.value as Widen<T>[typeof field]),
    });

    const submit = (e: FormEvent<HTMLFormElement>) => {
        e.preventDefault();
        const element = e.currentTarget;
        if (transform) form.transform((values) => transform(values as Widen<T>) as Values);
        form.post(action, { onError: () => shake(element), onFinish: () => form.reset(...secrets) });
    };

    return { data, errors, processing: form.processing, set, bind, submit };
}
