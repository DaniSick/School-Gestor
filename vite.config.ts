import tailwindcss from '@tailwindcss/vite';
import react from '@vitejs/plugin-react';
import laravel from 'laravel-vite-plugin';
import { resolve } from 'node:path';
import { defineConfig } from 'vite';

export default defineConfig({
    plugins: [
        laravel({
            input: ['resources/css/app.css', 'resources/js/app.tsx'],
            refresh: true,
        }),
        react(),
        tailwindcss(),
    ],
    build: {
        rolldownOptions: {
            output: {
                // Libraries change less often than the app: browsers keep them cached across releases.
                codeSplitting: {
                    groups: [
                        { name: 'react', test: /node_modules[\\/](react|react-dom|scheduler|@inertiajs)[\\/]/ },
                        { name: 'ui', test: /node_modules[\\/]/ },
                    ],
                },
            },
        },
    },
    resolve: {
        alias: { '@': resolve(import.meta.dirname, 'resources/js') },
    },
    server: {
        host: '0.0.0.0',
        hmr: { host: 'localhost' },
    },
});
