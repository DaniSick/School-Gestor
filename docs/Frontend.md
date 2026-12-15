# Frontend (React + Inertia)

Stack: React 19, TypeScript (strict), Inertia.js 3, Tailwind CSS 4, Vite 8, `lucide-react` icons, pnpm.

## Atomic design

```
resources/js/
├── app.tsx                 Inertia bootstrap; picks the layout by page name
├── components/
│   ├── atoms/              Smallest building blocks, no app knowledge
│   │                       Button, ButtonLink, Input, Select, Textarea, Checkbox, Label, Badge, Card, Money
│   ├── molecules/          Small compositions of atoms
│   │                       FormField, FormActions, PageHeader, FlashMessages, DeleteButton, EmptyState, Pagination
│   ├── organisms/          Feature-level blocks
│   │                       DataTable, AccountTree, JournalLinesEditor, ReportFilters, Sidebar, CompanySwitcher
│   └── templates/          Page shells: AppLayout, AuthLayout
├── pages/                  One file per Inertia page (= controller render name)
├── hooks/                  useEmpresaActiva (active company resolution)
├── lib/                    routes.ts (URL builders), format.ts (money/dates), cn.ts
└── types/                  Accounting data (as the Java API returns it) and shared props
```

Rules:

* A level may only import from levels **below** it (pages → templates → organisms → molecules → atoms).
* Each level has an `index.ts` barrel; import from `@/components/<level>`.
* Pages hold no styling decisions beyond layout; repeated UI goes into a component.
* URLs are never hard-coded in components: use `routes` from `@/lib/routes`.
* Money arithmetic in the browser uses cents (`toCents`/`fromCents`), matching the server.

## Layouts

Layouts are persistent and chosen centrally in `app.tsx`: pages under `Auth/` use `AuthLayout`, the
rest `AppLayout`. Pages stay layout-agnostic.

## Active company

`useEmpresaActiva()` resolves the company from the URL, then the last choice (localStorage), then the
first one. The sidebar builds company-scoped links from it; the switcher keeps the current section.

## Commands

```bash
pnpm dev         # Vite dev server with HMR
pnpm build       # production build into public/build
pnpm typecheck   # tsc --noEmit (runs in CI)
```
