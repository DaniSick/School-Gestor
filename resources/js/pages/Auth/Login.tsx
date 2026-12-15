import { Head, Link, useForm } from '@inertiajs/react';
import type { FormEvent } from 'react';
import { Button, Input } from '@/components/atoms';
import { CheckboxField, FormField } from '@/components/molecules';
import { routes } from '@/lib/routes';

export default function Login() {
    const form = useForm({ email: '', password: '', remember: false });

    const submit = (e: FormEvent) => {
        e.preventDefault();
        form.post(routes.login(), { onFinish: () => form.reset('password') });
    };

    return (
        <>
            <Head title="Iniciar sesión" />
            <h1 className="mb-6 text-xl font-semibold text-foreground">Iniciar sesión</h1>
            <form onSubmit={submit} className="space-y-4">
                <FormField label="Correo electrónico" error={form.errors.email}>
                    <Input type="email" autoComplete="username" autoFocus required value={form.data.email} onChange={(e) => form.setData('email', e.target.value)} />
                </FormField>
                <FormField label="Contraseña" error={form.errors.password}>
                    <Input type="password" autoComplete="current-password" required value={form.data.password} onChange={(e) => form.setData('password', e.target.value)} />
                </FormField>
                <CheckboxField label="Recordarme" checked={form.data.remember} onChange={(checked) => form.setData('remember', checked)} />
                <Button type="submit" className="w-full" disabled={form.processing}>
                    Entrar
                </Button>
            </form>
            <p className="mt-6 text-center text-sm text-muted-foreground">
                ¿No tienes cuenta?{' '}
                <Link href={routes.register()} className="font-medium text-primary hover:underline">
                    Regístrate
                </Link>
            </p>
        </>
    );
}
