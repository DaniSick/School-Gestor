import { Palette } from 'lucide-react';
import {
    Button,
    DropdownMenu,
    DropdownMenuContent,
    DropdownMenuRadioGroup,
    DropdownMenuRadioItem,
    DropdownMenuTrigger,
    ThemeSwatch,
} from '@/components/atoms';
import { useTheme } from '@/hooks/useTheme';
import { themes, type ThemeId } from '@/lib/themes';

/** Menu to choose the visual theme, with a miniature of each one. */
export function ThemeSwitcher() {
    const { theme, setTheme } = useTheme();

    return (
        <DropdownMenu>
            <DropdownMenuTrigger asChild>
                <Button variant="ghost" size="icon" aria-label="Cambiar tema">
                    <Palette />
                </Button>
            </DropdownMenuTrigger>
            <DropdownMenuContent align="end" className="w-60">
                <DropdownMenuRadioGroup value={theme} onValueChange={(value) => setTheme(value as ThemeId)}>
                    {themes.map((t) => (
                        <DropdownMenuRadioItem key={t.id} value={t.id} className="gap-3">
                            <ThemeSwatch theme={t.id} />
                            <span>
                                <span className="block font-medium">{t.label}</span>
                                <span className="block text-xs text-muted-foreground">{t.description}</span>
                            </span>
                        </DropdownMenuRadioItem>
                    ))}
                </DropdownMenuRadioGroup>
            </DropdownMenuContent>
        </DropdownMenu>
    );
}
