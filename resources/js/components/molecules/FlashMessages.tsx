import { usePage } from '@inertiajs/react';
import { CheckCircle2, XCircle } from 'lucide-react';
import type { SharedProps } from '@/types';

export function FlashMessages() {
    const { flash } = usePage<SharedProps>().props;

    if (!flash?.success && !flash?.error) return null;

    return (
        <div className="mb-4 space-y-2" role="status" aria-live="polite">
            {flash.success && (
                <p className="flex items-center gap-2 rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">
                    <CheckCircle2 className="size-4 shrink-0" /> {flash.success}
                </p>
            )}
            {flash.error && (
                <p className="flex items-center gap-2 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800">
                    <XCircle className="size-4 shrink-0" /> {flash.error}
                </p>
            )}
        </div>
    );
}
