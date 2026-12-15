import { Head, Link, useForm } from '@inertiajs/react';
import type { FormEvent } from 'react';
import { Button, Input } from '@/components/atoms';
import { FormField, OptionSelect } from '@/components/molecules';
import { routes } from '@/lib/routes';

export default function Register() {
    const form = useForm({ name: '', ap1: '', ap2: '', email: '', curp: '', sexo: '1', password: '', password_confirmation: '' });
    type Field = keyof typeof form.data;
    const bind = (field: Field) => ({
        value: form.data[field],
        onChange: (e: { target: { value: string } }) => form.setData(field, e.target.value),
    });

    const submit = (e: FormEvent) => {
        e.preventDefault();
        form.transform((data) => ({ ...data, curp: data.curp.toUpperCase() || null }) as never);
        form.post(routes.register(), { onFinish: () => form.reset('password', 'password_confirmation') });
    };

    return (
        <>
            <Head title="Registro" />
            <h1 className="mb-6 text-xl font-semibold text-foreground">Crear cuenta</h1>
            <form onSubmit={submit} className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                <FormField label="Nombre(s)" error={form.errors.name} className="sm:col-span-2">
                    <Input required autoFocus {...bind('name')} />
                </FormField>
                <FormField label="Primer apellido" error={form.errors.ap1}>
                    <Input required {...bind('ap1')} />
                </FormField>
                <FormField label="Segundo apellido" error={form.errors.ap2}>
                    <Input required {...bind('ap2')} />
                </FormField>
                <FormField label="Correo electrónico" error={form.errors.email} className="sm:col-span-2">
                    <Input type="email" autoComplete="email" required {...bind('email')} />
                </FormField>
                <FormField label="CURP (opcional)" error={form.errors.curp}>
                    <Input maxLength={18} className="uppercase" {...bind('curp')} />
                </FormField>
                <FormField label="Sexo" error={form.errors.sexo}>
                    <OptionSelect
                        options={[
                            { value: '1', label: 'Masculino' },
                            { value: '2', label: 'Femenino' },
                        ]}
                        value={form.data.sexo}
                        onChange={(value) => form.setData('sexo', value)}
                    />
                </FormField>
                <FormField label="Contraseña" error={form.errors.password}>
                    <Input type="password" autoComplete="new-password" required {...bind('password')} />
                </FormField>
                <FormField label="Confirmar contraseña" error={form.errors.password_confirmation}>
                    <Input type="password" autoComplete="new-password" required {...bind('password_confirmation')} />
                </FormField>
                <Button type="submit" className="sm:col-span-2" disabled={form.processing}>
                    Registrarme
                </Button>
            </form>
            <p className="mt-6 text-center text-sm text-muted-foreground">
                ¿Ya tienes cuenta?{' '}
                <Link href={routes.login()} className="font-medium text-primary hover:underline">
                    Inicia sesión
                </Link>
            </p>
        </>
    );
}
