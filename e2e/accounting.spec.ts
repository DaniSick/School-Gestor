import { expect, test, type Page } from '@playwright/test';
import { login, rfc, uid } from './helpers';

/** Creates a company through the UI and returns its id (it starts with the default chart of accounts). */
async function createEmpresa(page: Page): Promise<{ id: string; nombre: string }> {
    const nombre = `E2E Empresa ${uid()}`;
    await page.goto('/empresas/create');
    await page.getByLabel('Nombre comercial').fill(nombre);
    await page.getByLabel('Razón social').fill(`${nombre} S.A. de C.V.`);
    await page.getByLabel('RFC').fill(rfc());
    await page.getByLabel('Representante legal').fill('Juan Pérez');
    await page.getByLabel('Correo electrónico').fill('contacto@example.com');
    await page.getByLabel('Teléfono').fill('5550000000');
    await page.getByLabel('Fecha de constitución').fill('2020-01-15');
    await page.getByLabel('Dirección').fill('Av. Siempre Viva 742');
    await page.getByRole('button', { name: 'Guardar' }).click();

    await expect(page.getByText('Empresa registrada con éxito.')).toBeVisible();
    // Through the switcher: the list is paginated, so the new company may not be on its first page.
    await page.getByLabel('Empresa activa').selectOption({ label: nombre });
    await page.waitForURL(/\/empresas\/\d+\/cuentas$/);
    const id = page.url().match(/\/empresas\/(\d+)\/cuentas/)![1];
    return { id, nombre };
}

async function fillLine(page: Page, line: number, cuenta: RegExp, side: 'Cargo' | 'Abono', amount: string) {
    await page.getByLabel(`Cuenta de la línea ${line}`).selectOption({ label: (await optionLabel(page, line, cuenta)) });
    await page.getByLabel(`${side} de la línea ${line}`).fill(amount);
}

async function optionLabel(page: Page, line: number, pattern: RegExp): Promise<string> {
    const labels = await page.getByLabel(`Cuenta de la línea ${line}`).locator('option').allTextContents();
    const match = labels.find((l) => pattern.test(l));
    if (!match) throw new Error(`No account option matching ${pattern}`);
    return match;
}

test.beforeEach(async ({ page }) => {
    await login(page);
});

test('a new company starts with the base chart of accounts', async ({ page }) => {
    await createEmpresa(page);
    await expect(page.getByRole('heading', { name: 'Catálogo de cuentas' })).toBeVisible();
    await expect(page.getByText('Efectivo y Equivalentes')).toBeVisible();
    await expect(page.getByText('Caja', { exact: true })).toBeVisible();
});

test('posting a balanced entry updates balances and both reports', async ({ page }) => {
    const { id } = await createEmpresa(page);

    await page.goto(`/empresas/${id}/polizas/create`);
    await page.getByLabel('Tipo').selectOption({ index: 1 });
    await page.getByLabel('Fecha').fill('2026-12-10');
    await page.getByLabel('Descripción').fill('Depósito inicial E2E');
    await fillLine(page, 1, /^1102/, 'Cargo', '1500.50');
    await fillLine(page, 2, /^1101/, 'Abono', '1500.50');
    await expect(page.getByText('Cuadrada')).toBeVisible();
    await page.getByRole('button', { name: 'Guardar póliza' }).click();

    await expect(page.getByText('Póliza registrada con éxito.')).toBeVisible();
    await expect(page.getByRole('link', { name: 'Depósito inicial E2E' })).toBeVisible();

    // Balance rolls up to the parent account 1100.
    await page.goto(`/empresas/${id}/cuentas`);
    await expect(page.getByText('$1,500.50').first()).toBeVisible();

    // Trial balance (served by the Java service through Laravel).
    await page.goto(`/empresas/${id}/reportes`);
    const balanza = page.locator('form').first();
    await balanza.getByLabel('Desde').fill('2026-12-01');
    await balanza.getByLabel('Hasta').fill('2026-12-31');
    await balanza.getByRole('button', { name: 'Generar' }).click();
    await expect(page.getByRole('heading', { name: 'Balanza de comprobación' })).toBeVisible();
    await expect(page.getByRole('row', { name: /Totales/ })).toContainText('$1,500.50');

    const download = page.waitForEvent('download');
    await page.getByRole('link', { name: 'Descargar PDF' }).click();
    expect((await download).suggestedFilename()).toMatch(/^balanza_\d+_2026-12-01_2026-12-31\.pdf$/);

    await page.goto(`/empresas/${id}/reportes/diario?desde=2026-12-01&hasta=2026-12-31`);
    await expect(page.getByRole('heading', { name: 'Libro diario' })).toBeVisible();
    await expect(page.getByText('Depósito inicial E2E')).toBeVisible();
});

test('editing an entry replaces its amounts and balances', async ({ page }) => {
    const { id } = await createEmpresa(page);
    await page.goto(`/empresas/${id}/polizas/create`);
    await page.getByLabel('Tipo').selectOption({ index: 1 });
    await page.getByLabel('Descripción').fill('Por corregir');
    await fillLine(page, 1, /^1102/, 'Cargo', '300');
    await fillLine(page, 2, /^1101/, 'Abono', '300');
    await page.getByRole('button', { name: 'Guardar póliza' }).click();
    await expect(page.getByText('Póliza registrada con éxito.')).toBeVisible();

    await page.getByRole('row', { name: /Por corregir/ }).getByRole('link', { name: 'Editar' }).click();
    // The form opens with the stored lines.
    await expect(page.getByLabel('Cargo de la línea 1')).toHaveValue('300.00');
    await page.getByLabel('Cargo de la línea 1').fill('120.25');
    await page.getByLabel('Abono de la línea 2').fill('120.25');
    await page.getByRole('button', { name: 'Guardar póliza' }).click();
    await expect(page.getByText('Póliza actualizada con éxito.')).toBeVisible();

    await page.getByRole('link', { name: 'Por corregir' }).click();
    await expect(page.getByRole('row', { name: /Totales/ })).toContainText('$120.25');
    await page.goto(`/empresas/${id}/cuentas`);
    await expect(page.getByText('$120.25').first()).toBeVisible();
    await expect(page.getByText('$300.00')).toHaveCount(0);
});

test('an unbalanced entry is rejected by the server', async ({ page }) => {
    const { id } = await createEmpresa(page);

    await page.goto(`/empresas/${id}/polizas/create`);
    await page.getByLabel('Tipo').selectOption({ index: 1 });
    await page.getByLabel('Descripción').fill('Descuadrada');
    await fillLine(page, 1, /^1102/, 'Cargo', '100');
    await fillLine(page, 2, /^1101/, 'Abono', '99.99');
    await expect(page.getByText(/Diferencia: 0\.01/)).toBeVisible();
    await page.getByRole('button', { name: /Guardar/ }).click();

    await expect(page.getByText('Los totales de cargos y abonos deben ser iguales.')).toBeVisible();
    await expect(page).toHaveURL(new RegExp(`/empresas/${id}/polizas/create$`));
});

test('an account with movements cannot be deleted', async ({ page }) => {
    const { id } = await createEmpresa(page);
    await page.goto(`/empresas/${id}/polizas/create`);
    await page.getByLabel('Tipo').selectOption({ index: 1 });
    await page.getByLabel('Descripción').fill('Movimiento');
    await fillLine(page, 1, /^1102/, 'Cargo', '10');
    await fillLine(page, 2, /^1101/, 'Abono', '10');
    await page.getByRole('button', { name: 'Guardar póliza' }).click();
    await expect(page.getByText('Póliza registrada con éxito.')).toBeVisible();

    await page.goto(`/empresas/${id}/cuentas`);
    page.once('dialog', (d) => d.accept());
    await page.getByRole('button', { name: /Eliminar la cuenta 1101 Caja/ }).click();
    await expect(page.getByText('No se puede eliminar: la cuenta o sus subcuentas tienen movimientos.')).toBeVisible();
});
