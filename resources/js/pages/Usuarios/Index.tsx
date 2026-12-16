import { Head, router } from '@inertiajs/react';
import { Pencil, Plus, Search } from 'lucide-react';
import { useState, type FormEvent } from 'react';
import { Badge, Button, ButtonLink, Input } from '@/components/atoms';
import { PageHeader, Pagination } from '@/components/molecules';
import { DataTable } from '@/components/organisms';
import { routes } from '@/lib/routes';
import type { Paginated, Usuario } from '@/types';

export default function UsuariosIndex({ usuarios, buscar }: { usuarios: Paginated<Usuario & { empresas: number }>; buscar: string }) {
    const [texto, setTexto] = useState(buscar);

    const submit = (e: FormEvent) => {
        e.preventDefault();
        router.get(routes.usuarios.index(), texto.trim() ? { buscar: texto.trim() } : {}, { preserveState: true });
    };

    return (
        <>
            <Head title="Usuarios" />
            <PageHeader
                title="Usuarios"
                subtitle="Cuentas de la aplicación. El acceso a cada empresa se asigna en su sección Accesos."
                actions={
                    <ButtonLink href={routes.usuarios.create()}>
                        <Plus /> Nuevo usuario
                    </ButtonLink>
                }
            />
            <form onSubmit={submit} role="search" className="mb-4 flex max-w-md gap-2">
                <Input type="search" aria-label="Buscar usuarios" placeholder="Nombre o correo…" value={texto} onChange={(e) => setTexto(e.target.value)} />
                <Button type="submit" variant="outline">
                    <Search /> Buscar
                </Button>
            </form>
            <DataTable
                rows={usuarios.data}
                rowKey={(u) => u.id}
                empty="Ningún usuario coincide con la búsqueda."
                after={<Pagination result={usuarios} />}
                columns={[
                    { header: 'Nombre', cell: (u) => <span className="font-medium">{`${u.name} ${u.ap1} ${u.ap2}`.trim()}</span> },
                    { header: 'Correo', cell: (u) => u.email },
                    { header: 'Rol', cell: (u) => <Badge variant={u.superAdmin ? 'info' : 'secondary'}>{u.superAdmin ? 'Súper admin' : 'Usuario'}</Badge> },
                    { header: 'Empresas', align: 'right', cell: (u) => (u.superAdmin ? 'Todas' : u.empresas) },
                    { header: 'Estado', cell: (u) => <Badge variant={u.activo ? 'success' : 'warning'}>{u.activo ? 'Activo' : 'Desactivado'}</Badge> },
                    {
                        header: 'Acciones',
                        align: 'right',
                        cell: (u) => (
                            <ButtonLink href={routes.usuarios.edit(u.id)} variant="ghost" size="sm" aria-label={`Editar a ${u.name}`}>
                                <Pencil /> Editar
                            </ButtonLink>
                        ),
                    },
                ]}
            />
        </>
    );
}
