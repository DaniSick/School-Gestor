import { Head } from '@inertiajs/react';
import { CloudOff } from 'lucide-react';
import { Button, Card } from '@/components/atoms';

/** Shown when a page cannot load its data from the accounting core. */
export default function LedgerError({ message }: { message: string }) {
    return (
        <>
            <Head title="Contabilidad no disponible" />
            <Card className="mx-auto flex max-w-lg flex-col items-center gap-4 p-10 text-center">
                <CloudOff className="size-10 text-muted-foreground" aria-hidden />
                <h1 className="text-xl font-semibold text-foreground">No pudimos cargar esta página</h1>
                <p className="text-sm text-muted-foreground">{message}</p>
                <Button onClick={() => window.location.reload()}>Reintentar</Button>
            </Card>
        </>
    );
}
