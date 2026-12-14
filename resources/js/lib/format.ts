const currency = new Intl.NumberFormat('es-MX', { style: 'currency', currency: 'MXN' });
const date = new Intl.DateTimeFormat('es-MX', { dateStyle: 'medium', timeZone: 'UTC' });

/** Formats a decimal string/number as MXN. */
export const money = (value: string | number | null | undefined): string => currency.format(Number(value ?? 0));

/** Formats an ISO date (YYYY-MM-DD or full ISO) without timezone shifts. */
export const formatDate = (value: string): string => date.format(new Date(value.length === 10 ? `${value}T00:00:00Z` : value));

/** Integer cents arithmetic to avoid float drift when summing amounts client-side. */
export const toCents = (value: string | number | null | undefined): number => Math.round(Number(value || 0) * 100);
export const fromCents = (cents: number): string => (cents / 100).toFixed(2);
