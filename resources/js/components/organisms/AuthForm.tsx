import { Head, Link } from '@inertiajs/react';
import { ArrowRight, Loader2 } from 'lucide-react';
import type { FormEvent, ReactNode } from 'react';
import { Button } from '@/components/atoms';

interface AuthFormProps {
    title: string;
    subtitle: string;
    submitLabel: string;
    processing: boolean;
    onSubmit: (e: FormEvent<HTMLFormElement>) => void;
    /** Way to the sibling screen, e.g. from sign-in to sign-up. */
    alternate: { question: string; label: string; href: string };
    /** Fields, laid out on two columns; use `sm:col-span-2` for a full row. */
    children: ReactNode;
}

/** Shared body of the signed-out screens: heading, fields, submit button and link to the other screen. */
export function AuthForm({ title, subtitle, submitLabel, processing, onSubmit, alternate, children }: AuthFormProps) {
    return (
        <div className="stagger">
            <Head title={title} />
            <div className="mb-8">
                <h1 className="text-3xl font-semibold tracking-tight text-balance">{title}</h1>
                <p className="mt-2 text-sm text-muted-foreground">{subtitle}</p>
            </div>
            <form onSubmit={onSubmit} className="stagger grid grid-cols-1 items-start gap-x-4 gap-y-5 sm:grid-cols-2">
                {children}
                <Button type="submit" size="lg" className="group sm:col-span-2" disabled={processing} aria-busy={processing}>
                    {submitLabel}
                    {processing ? (
                        <Loader2 className="animate-spin" aria-hidden />
                    ) : (
                        <ArrowRight className="transition-transform group-hover:translate-x-1" aria-hidden />
                    )}
                </Button>
            </form>
            <p className="mt-8 text-center text-sm text-muted-foreground">
                {alternate.question}{' '}
                <Link href={alternate.href} className="font-medium text-primary underline-offset-4 hover:underline">
                    {alternate.label}
                </Link>
            </p>
        </div>
    );
}
