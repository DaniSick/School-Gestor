import '../css/app.css';

import { createInertiaApp } from '@inertiajs/react';
import { createRoot } from 'react-dom/client';
import { AppLayout, AuthLayout } from '@/components/templates';

const pages = import.meta.glob('./pages/**/*.tsx');

createInertiaApp({
    title: (title) => (title ? `${title} · LedgerFlow` : 'LedgerFlow'),
    resolve: async (name) => {
        const page = pages[`./pages/${name}.tsx`];
        if (!page) throw new Error(`Page not found: ${name}`);
        return ((await page()) as { default: never }).default;
    },
    // Persistent layouts: chosen by page name so pages stay layout-agnostic.
    layout: (name) => (name.startsWith('Auth/') ? AuthLayout : AppLayout),
    setup({ el, App, props }) {
        createRoot(el).render(<App {...props} />);
    },
    progress: { color: 'var(--primary)' },
});
