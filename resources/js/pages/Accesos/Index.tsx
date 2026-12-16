import { Head, router, useForm } from '@inertiajs/react';
import { UserMinus, UserPlus } from 'lucide-react';
import type { FormEvent } from 'react';
import { Badge, Button, Card, Input } from '@/components/atoms';
import { ConfirmButton, FormField, OptionSelect, PageHeader } from '@/components/molecules';
import { DataTable } from '@/components/organisms';
import { rolesEmpresa } from '@/lib/roles';
import { routes } from '@/lib/routes';
import type { Acceso, EmpresaRef, RolEmpresa } from '@/types';

export default function AccesosIndex({ empresa, accesos }: { empresa: EmpresaRef; accesos: Acceso[] }) {
    const form = useForm<{ email: string; rol: RolEmpresa }>({ email: '', rol: 'contador' });

    const submit = (e: FormEvent) => {
        e.preventDefault();
        form.post(routes.accesos.index(empresa.id), { preserveScroll: true, onSuccess: () => form.reset() });
    };

    return (
        <>
            <Head title="Accesos" />
            <PageHeader title="Accesos" subtitle={`${empresa.nombre} · quién puede entrar y qué puede hacer.`} />

            <Card className="mb-6 p-6">
                <form onSubmit={submit} className="grid grid-cols-1 items-start gap-4 sm:grid-cols-[1fr_12rem_auto]">
                    <FormField label="Correo del usuario" error={form.errors.email} hint="La persona debe tener ya una cuenta registrada.">
                        <Input type="email" required value={form.data.email} onChange={(e) => form.setData('email', e.target.value)} />
                    </FormField>
                    <FormField label="Rol" error={form.errors.rol}>
                        <OptionSelect options={rolesEmpresa} value={form.data.rol} onChange={(rol) => form.setData('rol', rol as RolEmpresa)} />
                    </FormField>
                    <Button type="submit" className="sm:mt-5" disabled={form.processing}>
                        <UserPlus /> Dar acceso
                    </Button>
                </form>
                <dl className="grid gap-4 border-t pt-5 text-sm sm:grid-cols-3">
                    {rolesEmpresa.map((r) => (
                        <div key={r.value}>
                            <dt className="font-medium">{r.label}</dt>
                            <dd className="text-muted-foreground">{r.description}</dd>
                        </div>
                    ))}
                </dl>
            </Card>

            <DataTable
                rows={accesos}
                rowKey={(a) => a.usuarioId}
                empty="Nadie tiene acceso asignado a esta empresa. Solo la ve el súper admin."
                columns={[
                    {
                        header: 'Usuario',
                        cell: (a) => (
                            <span className="flex items-center gap-2 font-medium">
                                {a.nombre} {!a.activo && <Badge variant="secondary">Desactivado</Badge>}
                            </span>
                        ),
                    },
                    { header: 'Correo', cell: (a) => a.email },
                    {
                        header: 'Rol',
                        cell: (a) => (
                            <OptionSelect
                                className="w-40"
                                aria-label={`Rol de ${a.nombre}`}
                                options={rolesEmpresa}
                                value={a.rol}
                                onChange={(rol) => router.put(routes.accesos.show(empresa.id, a.usuarioId), { rol }, { preserveScroll: true })}
                            />
                        ),
                    },
                    {
                        header: 'Acciones',
                        align: 'right',
                        cell: (a) => (
                            <ConfirmButton
                                url={routes.accesos.show(empresa.id, a.usuarioId)}
                                label={`Quitar acceso a ${a.nombre}`}
                                icon={<UserMinus />}
                                question={`¿Quitar el acceso a ${a.nombre}?`}
                                consequence={`Dejará de ver ${empresa.nombre} de inmediato. Su cuenta de usuario se conserva.`}
                                confirmLabel="Quitar acceso"
                            />
                        ),
                    },
                ]}
            />
        </>
    );
}
