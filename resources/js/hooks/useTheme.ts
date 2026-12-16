import { useSyncExternalStore } from 'react';
import { DEFAULT_THEME, isTheme, THEME_STORAGE_KEY, type ThemeId } from '@/lib/themes';

/** `<html data-theme>` is the source of truth: the page sets it before React starts. */
function currentTheme(): ThemeId {
    const theme = document.documentElement.dataset.theme;
    return isTheme(theme) ? theme : DEFAULT_THEME;
}

function applyTheme(theme: string | null) {
    document.documentElement.dataset.theme = isTheme(theme) ? theme : DEFAULT_THEME;
}

function subscribe(onChange: () => void): () => void {
    const observer = new MutationObserver(onChange);
    observer.observe(document.documentElement, { attributeFilter: ['data-theme'] });

    // Keeps other open tabs in step.
    const onStorage = (e: StorageEvent) => {
        if (e.key === THEME_STORAGE_KEY) applyTheme(e.newValue);
    };
    window.addEventListener('storage', onStorage);

    return () => {
        observer.disconnect();
        window.removeEventListener('storage', onStorage);
    };
}

/** The active visual theme, remembered in this browser. */
export function useTheme(): { theme: ThemeId; setTheme: (theme: ThemeId) => void } {
    const theme = useSyncExternalStore(subscribe, currentTheme);

    const setTheme = (next: ThemeId) => {
        applyTheme(next);
        window.localStorage.setItem(THEME_STORAGE_KEY, next);
    };

    return { theme, setTheme };
}
