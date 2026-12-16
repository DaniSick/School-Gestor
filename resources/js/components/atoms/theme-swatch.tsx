import type { ThemeId } from '@/lib/themes';

/** Miniature of a theme, painted with that theme's own tokens whatever the active one is. */
export function ThemeSwatch({ theme }: { theme: ThemeId }) {
    return (
        <span data-theme={theme} aria-hidden className="flex h-8 w-12 shrink-0 overflow-hidden rounded-md border border-input bg-background">
            <span className="w-3.5 border-r border-sidebar-border bg-sidebar" />
            <span className="flex flex-1 flex-col justify-center gap-1 px-1.5">
                <span className="h-1.5 rounded-full bg-primary" />
                <span className="h-1 w-3/4 rounded-full bg-muted-foreground" />
            </span>
        </span>
    );
}
