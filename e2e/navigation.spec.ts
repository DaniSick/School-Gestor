import { expect, test } from '@playwright/test';
import { login } from './helpers';

test('main sections are reachable from the navigation', async ({ page, isMobile }) => {
    await login(page);

    for (const [link, heading] of [
        ['Empresas', 'Empresas'],
        ['Catálogo de cuentas', 'Catálogo de cuentas'],
        ['Tipos de póliza', 'Tipos de póliza'],
        ['Pólizas', 'Pólizas'],
        ['Reportes', 'Reportes'],
    ] as const) {
        if (isMobile) await page.getByRole('button', { name: 'Abrir menú' }).click();
        await page.getByRole('navigation', { name: 'Navegación principal' }).getByRole('link', { name: link, exact: true }).click();
        await expect(page.getByRole('heading', { level: 1, name: heading })).toBeVisible();
    }
});
