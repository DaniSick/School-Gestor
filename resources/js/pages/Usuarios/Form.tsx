import { Head, useForm } from '@inertiajs/react';
import type { FormEvent } from 'react';
import { Card, Input } from '@/components/atoms';
import { CheckboxField, FormActions, FormField, PageHeader, PasswordInput } from '@/components/molecules';
import { routes } from '@/lib/routes';
import type { Usuario } from '@/types';

export default function UsuarioForm({ usuario }: { usuario?: Usuario }) {
    const form = useForm({
        name: usuario?.name ?? '',
        ap1: usuario?.ap1 ?? '',
        ap2: usuario?.ap2 ?? '',
        email: usuario?.email ?? '',
        password: '',
        password_confirmation: '',
        super_admin: usuario?.superAdmin ?? false,
        activo: usuario?.activo ?? true,
    });
    const title = usuario ? 'Editar usuario' : 'Nuevo usuario';

    const submit = (e: FormEvent) => {
        e.preventDefault();
        if (usuario) form.put(routes.usuarios.show(usuario.id));
        else form.post(routes.usuarios.index());
    };

    return (
        <>
            <Head title={title} />
            <PageHeader title={title} subtitle={usuario?.email} />
            <Card className="max-w-2xl p-6">
                <form onSubmit={submit} className="grid grid-cols-1 items-start gap-5 sm:grid-cols-2">
                    <FormField label="Nombre(s)" error={form.errors.name} className="sm:col-span-2">
                        <Input required value={form.data.name} onChange={(e) => form.setData('name', e.target.value)} />
                    </FormField>
                    <FormField label="Primer apellido" error={form.errors.ap1}>
                        <Input required value={form.data.ap1} onChange={(e) => form.setData('ap1', e.target.value)} />
                    </FormField>
                    <FormField label="Segundo apellido (opcional)" error={form.errors.ap2}>
                        <Input value={form.data.ap2} onChange={(e) => form.setData('ap2', e.target.value)} />
                    </FormField>
                    <FormField label="Correo electrónico" error={form.errors.email} className="sm:col-span-2">
                        <Input type="email" autoComplete="off" required value={form.data.email} onChange={(e) => form.setData('email', e.target.value)} />
                    </FormField>
                    <FormField
                        label={usuario ? 'Nueva contraseña' : 'Contraseña'}
                        hint={usuario ? 'Déjala vacía para conservar la actual. Cambiarla cierra sus sesiones.' : 'Mínimo 8 caracteres.'}
                        error={form.errors.password}
                    >
                        <PasswordInput autoComplete="new-password" required={!usuario} value={form.data.password} onChange={(e) => form.setData('password', e.target.value)} />
                    </FormField>
                    <FormField label="Confirmar contraseña" error={form.errors.password_confirmation}>
                        <PasswordInput
                            autoComplete="new-password"
                            required={!usuario || form.data.password !== ''}
                            value={form.data.password_confirmation}
                            onChange={(e) => form.setData('password_confirmation', e.target.value)}
                        />
                    </FormField>
                    <div className="space-y-4 sm:col-span-2">
                        <div>
                            <CheckboxField label="Súper admin" checked={form.data.super_admin} onChange={(v) => form.setData('super_admin', v)} />
                            <p className="mt-1 text-xs text-muted-foreground">Administra usuarios y tiene acceso total a todas las empresas.</p>
                            {form.errors.super_admin && <p className="mt-1 text-sm text-destructive">{form.errors.super_admin}</p>}
                        </div>
                        <div>
                            <CheckboxField label="Cuenta activa" checked={form.data.activo} onChange={(v) => form.setData('activo', v)} />
                            <p className="mt-1 text-xs text-muted-foreground">Al desactivarla, la persona sale de la aplicación y no puede volver a entrar.</p>
                            {form.errors.activo && <p className="mt-1 text-sm text-destructive">{form.errors.activo}</p>}
                        </div>
                    </div>
                    <div className="sm:col-span-2">
                        <FormActions cancelHref={routes.usuarios.index()} processing={form.processing} />
                    </div>
                </form>
            </Card>
        </>
    );
}
