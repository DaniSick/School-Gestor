import { expect, test, type Page } from '@playwright/test';
import { ADMIN, choose, login, rfc, uid } from './helpers';

async function register(page: Page, name = 'Ana'): Promise<string> {
    const email = `e2e-${uid()}@example.com`;
    await page.goto('/register');
    await page.getByLabel('Nombre(s)').fill(name);
    await page.getByLabel('Primer apellido').fill('López');
    await page.getByLabel('Segundo apellido').fill('Ruiz');
    await page.getByLabel('Correo electrónico').fill(email);
    await page.getByLabel('Contraseña', { exact: true }).fill('secret-pass-123');
    await page.getByLabel('Confirmar contraseña').fill('secret-pass-123');
    await page.getByRole('button', { name: 'Registrarme' }).click();
    await expect(page).toHaveURL(/\/login$/);
    await login(page, email, 'secret-pass-123');
    return email;
}

async function createEmpresa(page: Page): Promise<{ id: string; nombre: string }> {
    const nombre = `E2E Acceso ${uid()}`;
    await page.goto('/empresas/create');
    await page.getByLabel('Nombre comercial').fill(nombre);
    await page.getByLabel('Razón social').fill(`${nombre} S.A.`);
    await page.getByLabel('RFC').fill(rfc());
    await page.getByLabel('Representante legal').fill('Juan Pérez');
    await page.getByLabel('Correo electrónico').fill('contacto@example.com');
    await page.getByLabel('Teléfono').fill('5550000000');
    await page.getByLabel('Fecha de constitución').fill('2020-01-15');
    await page.getByLabel('Dirección').fill('Av. Siempre Viva 742');
    await page.getByRole('button', { name: 'Guardar' }).click();
    await expect(page.getByText('Empresa registrada con éxito.')).toBeVisible();
    await choose(page, 'Empresa activa', nombre);
    await page.waitForURL(/\/empresas\/\d+\/cuentas$/);
    return { id: page.url().match(/\/empresas\/(\d+)\//)![1], nombre };
}

test('a new user only sees what they own or were given, with the rights of their role', async ({ browser }) => {
    test.slow(); // two people, each with their own session
    const ana = await (await browser.newContext()).newPage();
    const owner = await (await browser.newContext()).newPage();
    const email = await register(ana);
    await register(owner, 'Olga');

    // Nothing to see at first: not the companies of others, nor user management.
    await ana.goto('/empresas');
    await expect(ana.getByText(/Aún no tienes empresas/)).toBeVisible();
    await expect(ana.getByRole('link', { name: 'Usuarios' })).toHaveCount(0);
    expect((await ana.goto('/usuarios'))?.status()).toBe(403);

    const { id, nombre } = await createEmpresa(owner);
    expect((await ana.goto(`/empresas/${id}/cuentas`))?.status()).toBe(404);

    // Read only.
    await owner.getByRole('link', { name: 'Accesos' }).click();
    await owner.getByLabel('Correo del usuario').fill(email);
    await choose(owner, /^Rol$/, 'Consulta');
    await owner.getByRole('button', { name: 'Dar acceso' }).click();
    await expect(owner.getByText('Acceso otorgado con éxito.')).toBeVisible();

    await ana.goto(`/empresas/${id}/cuentas`);
    await expect(ana.getByText('Efectivo y Equivalentes')).toBeVisible();
    await expect(ana.getByRole('link', { name: 'Nueva cuenta' })).toHaveCount(0);
    await expect(ana.getByRole('button', { name: /^Eliminar/ })).toHaveCount(0);
    await expect(ana.getByRole('link', { name: 'Accesos' })).toHaveCount(0);

    // Accountant.
    await choose(owner, 'Rol de Ana López', 'Contador');
    await expect(owner.getByText('Rol actualizado con éxito.')).toBeVisible();
    await ana.reload();
    await expect(ana.getByRole('link', { name: 'Nueva cuenta' })).toBeVisible();
    await ana.goto('/empresas');
    await expect(ana.getByRole('row', { name: nombre })).toContainText('Contador');
    await expect(ana.getByRole('row', { name: nombre }).getByRole('link', { name: 'Editar' })).toHaveCount(0);
});

test('the super admin deactivates a user, who is signed out', async ({ browser }) => {
    const ana = await (await browser.newContext()).newPage();
    const admin = await (await browser.newContext()).newPage();
    const email = await register(ana);

    await login(admin, ADMIN.email, ADMIN.password);
    await admin.getByRole('link', { name: 'Usuarios' }).click();
    await admin.getByLabel('Buscar usuarios').fill(email);
    await admin.getByRole('button', { name: 'Buscar' }).click();
    await admin.getByRole('row', { name: email }).getByRole('link', { name: /Editar/ }).click();
    await admin.getByLabel('Cuenta activa').click();
    await admin.getByRole('button', { name: 'Guardar' }).click();
    await expect(admin.getByText('Usuario actualizado con éxito.')).toBeVisible();

    await ana.goto('/empresas');
    await expect(ana).toHaveURL(/\/login$/);
    await expect(ana.getByText(/Tu cuenta está desactivada/)).toBeVisible();
});
