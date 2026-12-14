import { useForm } from '@inertiajs/react';
import type { FormEvent } from 'react';
import { Button, Checkbox, Input } from '@/components/atoms';
import { FormField } from '@/components/molecules';

export interface ReportFilterValues {
    desde: string;
    hasta: string;
    incluirSinMovimientos?: boolean;
}

interface ReportFiltersProps {
    action: string;
    initial: ReportFilterValues;
    showEmptyToggle?: boolean;
    submitLabel?: string;
}

/** Date-range form that GETs a report page, so results are bookmarkable. */
export function ReportFilters({ action, initial, showEmptyToggle, submitLabel = 'Generar' }: ReportFiltersProps) {
    const form = useForm<ReportFilterValues>({ ...initial, incluirSinMovimientos: Boolean(initial.incluirSinMovimientos) });

    const submit = (e: FormEvent) => {
        e.preventDefault();
        form.transform((data) => ({ ...data, incluirSinMovimientos: data.incluirSinMovimientos ? '1' : '0' }) as unknown as ReportFilterValues);
        form.get(action, { preserveScroll: true });
    };

    return (
        <form onSubmit={submit} className="flex flex-wrap items-end gap-4">
            <FormField label="Desde" error={form.errors.desde}>
                <Input type="date" value={form.data.desde} onChange={(e) => form.setData('desde', e.target.value)} required />
            </FormField>
            <FormField label="Hasta" error={form.errors.hasta}>
                <Input type="date" value={form.data.hasta} onChange={(e) => form.setData('hasta', e.target.value)} required />
            </FormField>
            {showEmptyToggle && (
                <div className="pb-2">
                    <Checkbox
                        id="incluir-sin-movimientos"
                        label="Incluir cuentas sin movimientos"
                        checked={Boolean(form.data.incluirSinMovimientos)}
                        onChange={(e) => form.setData('incluirSinMovimientos', e.target.checked)}
                    />
                </div>
            )}
            <Button type="submit" loading={form.processing}>
                {submitLabel}
            </Button>
        </form>
    );
}
