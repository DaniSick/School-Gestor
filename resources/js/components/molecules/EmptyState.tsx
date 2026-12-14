import type { ReactNode } from 'react';
import { Inbox } from 'lucide-react';

export function EmptyState({ title, action }: { title: string; action?: ReactNode }) {
    return (
        <div className="flex flex-col items-center gap-3 px-6 py-12 text-center">
            <Inbox className="size-8 text-slate-300" aria-hidden />
            <p className="text-sm text-slate-500">{title}</p>
            {action}
        </div>
    );
}
