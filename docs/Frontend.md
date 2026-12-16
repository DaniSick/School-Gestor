# Frontend (React + Inertia)

Stack: React 19, TypeScript (strict), Inertia.js 3, shadcn/ui on Radix, Tailwind CSS 4, Vite 8, `lucide-react` icons, pnpm.

## Atomic design

```
resources/js/
├── app.tsx                 Inertia bootstrap; picks the layout by page name
├── components/
│   ├── atoms/              shadcn/ui components, plus ButtonLink, Money, BalanceScale and ThemeSwatch
│   ├── molecules/          Small compositions of atoms
│   │                       FormField, OptionSelect, Combobox, CheckboxField, DeleteButton, Pagination, FlashToaster, PasswordInput, ThemeSwitcher…
│   ├── organisms/          Feature-level blocks
│   │                       DataTable, AccountTree, JournalLinesEditor, ReportFilters, Sidebar, CompanySwitcher, AuthForm, AuthShowcase
│   └── templates/          Page shells: AppLayout, AuthLayout
├── pages/                  One file per Inertia page (= controller render name)
├── hooks/                  useEmpresaActiva (active company resolution), useTheme (visual theme), useAuthForm (sign-in and sign-up), usePermisos (what a role may do)
├── lib/                    routes.ts (URL builders), format.ts (money/dates), themes.ts (available themes), roles.ts (company roles)
└── types/                  Accounting data (as the Java API returns it) and shared props
```

Rules:

* A level may only import from levels **below** it (pages → templates → organisms → molecules → atoms).
* Each level has an `index.ts` barrel; import from `@/components/<level>`.
* Pages hold no styling decisions beyond layout; repeated UI goes into a component.
* URLs are never hard-coded in components: use `routes` from `@/lib/routes`.
* Money arithmetic in the browser uses cents (`toCents`/`fromCents`), matching the server.

## Design system

* **Atoms are shadcn/ui components**, generated into `components/atoms` (see `components.json`) and owned by this
  repository. Add one with `pnpm dlx shadcn@latest add <name>`, then export it from `atoms/index.ts`. Radix provides
  keyboard support, focus handling and ARIA roles.
* **Colors are roles, not values:** use `bg-primary`, `text-muted-foreground` or `text-destructive`, never palette
  classes such as `slate-500`. The tokens are in `resources/css/app.css`.
* **Choosing from a list:** `OptionSelect` for short fixed lists, `Combobox` (searchable) for lists that grow, such as
  accounts or companies.
* **Feedback:** server messages appear as toasts. Errors stay until they are closed or the user moves to another page.
  Deleting always asks for confirmation through `DeleteButton`.

## Themes

| Theme | `data-theme` | Look |
|---|---|---|
| Lúcido (default) | `lucido` | White surfaces, clear blue |
| Moderno | `moderno` | Pastel violet surfaces, rounder corners |
| Oscuro | `oscuro` | Ink-blue dark surfaces |

* The user picks one with `ThemeSwitcher` (top bar and sign-in pages). It is kept in this browser (localStorage), not in
  the account, and an inline script in `app.blade.php` applies it before the first paint.
* **Adding a theme:** one `[data-theme='…']` block in `app.css` with every token, plus an entry in `lib/themes.ts`.
  Components need no changes. For another dark theme, also extend the `dark` variant in `app.css`.
* Keep text at a contrast of 4.5:1 or more against its surface, also in badges and the sidebar.

## Layouts

Layouts are persistent and chosen centrally in `app.tsx`: pages under `Auth/` use `AuthLayout`, the
rest `AppLayout`. Pages stay layout-agnostic.

### Signed-out screens

`Login` and `Register` only declare their fields. `useAuthForm` binds, sends, clears passwords and shakes a rejected
form; `AuthForm` draws the heading, fields, button and link to the other screen. `AuthLayout` persists between both, so
its halves slide across, and `AuthShowcase` plays once how an entry balances. With reduced motion everything appears in
its final state. The `stagger` utility in `app.css` makes the children of an element enter one after another.

## Active company

`useEmpresaActiva()` resolves the company from the URL, then the last choice (localStorage), then the
first one. The sidebar builds company-scoped links from it; the switcher keeps the current section.

## Commands

```bash
pnpm dev         # Vite dev server with HMR
pnpm build       # production build into public/build
pnpm typecheck   # tsc --noEmit (runs in CI)
```
