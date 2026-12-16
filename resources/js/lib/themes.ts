/** Visual themes. Each id has its block of tokens in resources/css/app.css. */
export const themes = [
    { id: 'lucido', label: 'Lúcido', description: 'Claro y luminoso' },
    { id: 'moderno', label: 'Moderno', description: 'Violetas pastel' },
    { id: 'oscuro', label: 'Oscuro', description: 'Descansa la vista' },
] as const;

export type ThemeId = (typeof themes)[number]['id'];

export const DEFAULT_THEME: ThemeId = 'lucido';

/** Also read by the inline script in resources/views/app.blade.php. */
export const THEME_STORAGE_KEY = 'ledgerflow.tema';

export const isTheme = (value: unknown): value is ThemeId => themes.some((t) => t.id === value);
