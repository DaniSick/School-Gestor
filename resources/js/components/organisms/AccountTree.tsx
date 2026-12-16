import { cn } from 'cn';
import { ChevronRight, Pencil } from 'lucide-react';
import { useMemo, useState } from 'react';
import { Badge, ButtonLink, Card, Money } from '@/components/atoms';
import { DeleteButton, EmptyState } from '@/components/molecules';
import { fromCents, toCents } from '@/lib/format';
import { routes } from '@/lib/routes';
import type { Cuenta } from '@/types';

interface Node extends Cuenta {
    children: Node[];
}

/** Builds the hierarchy from a flat list in O(n). */
function buildTree(cuentas: Cuenta[]): Node[] {
    const byId = new Map<number, Node>(cuentas.map((c) => [c.id, { ...c, children: [] }]));
    const roots: Node[] = [];
    byId.forEach((node) => {
        const parent = node.parentId ? byId.get(node.parentId) : undefined;
        (parent ? parent.children : roots).push(node);
    });
    return roots;
}

function Row({ node, depth, empresaId, editable }: { node: Node; depth: number; empresaId: number; editable: boolean }) {
    const [open, setOpen] = useState(depth === 0);
    const hasChildren = node.children.length > 0;
    const saldo = fromCents(toCents(node.cargo) - toCents(node.haber));

    return (
        <>
            <div className="grid grid-cols-[1fr_auto_auto] items-center gap-3 border-b px-4 py-2.5 text-sm hover:bg-muted/50 md:grid-cols-[1fr_8rem_8rem_8rem_auto]">
                <div className="flex min-w-0 items-center gap-2" style={{ paddingLeft: `${depth * 1.25}rem` }}>
                    <button
                        type="button"
                        onClick={() => setOpen(!open)}
                        disabled={!hasChildren}
                        aria-expanded={hasChildren ? open : undefined}
                        aria-label={open ? 'Contraer' : 'Expandir'}
                        className="rounded p-0.5 text-muted-foreground enabled:hover:bg-muted disabled:invisible"
                    >
                        <ChevronRight className={cn('size-4 transition-transform', open && 'rotate-90')} />
                    </button>
                    <span className="font-mono text-muted-foreground">{node.numero}</span>
                    <span className={cn('truncate', node.tipo === 'acumulativa' && 'font-semibold')}>{node.nombre}</span>
                    <Badge variant={node.tipo === 'detalle' ? 'info' : 'secondary'} className="hidden sm:inline-flex">
                        {node.tipo}
                    </Badge>
                </div>
                <Money value={node.cargo} className="hidden text-right md:block" />
                <Money value={node.haber} className="hidden text-right md:block" />
                <Money value={saldo} className="text-right font-medium" />
                {editable && (
                    <div className="flex justify-end gap-1">
                        <ButtonLink href={routes.cuentas.edit(empresaId, node.id)} variant="ghost" size="icon-sm" aria-label={`Editar ${node.nombre}`}>
                            <Pencil />
                        </ButtonLink>
                        <DeleteButton url={routes.cuentas.show(empresaId, node.id)} subject={`la cuenta ${node.numero} ${node.nombre}`} />
                    </div>
                )}
            </div>
            {open && node.children.map((child) => <Row key={child.id} node={child} depth={depth + 1} empresaId={empresaId} editable={editable} />)}
        </>
    );
}

export function AccountTree({ cuentas, empresaId, editable }: { cuentas: Cuenta[]; empresaId: number; editable: boolean }) {
    const tree = useMemo(() => buildTree(cuentas), [cuentas]);

    return (
        <Card className="gap-0 overflow-hidden py-0">
            <div className="hidden grid-cols-[1fr_8rem_8rem_8rem_auto] gap-4 bg-muted/50 px-4 py-3 text-sm font-semibold text-muted-foreground md:grid">
                <span>Cuenta</span>
                <span className="text-right">Cargos</span>
                <span className="text-right">Abonos</span>
                <span className="text-right">Saldo</span>
                {editable && <span className="w-20" />}
            </div>
            {tree.length === 0 ? (
                <EmptyState title="Esta empresa no tiene cuentas." />
            ) : (
                tree.map((node) => <Row key={node.id} node={node} depth={0} empresaId={empresaId} editable={editable} />)
            )}
        </Card>
    );
}
