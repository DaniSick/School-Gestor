import { expect, type Page } from '@playwright/test';

export const ADMIN = { email: 'admin@example.com', password: 'password' };

export async function login(page: Page, email = ADMIN.email, password = ADMIN.password) {
    await page.goto('/login');
    await page.getByLabel('Correo electrónico').fill(email);
    await page.getByLabel('Contraseña', { exact: true }).fill(password);
    await page.getByRole('button', { name: 'Entrar' }).click();
    await expect(page).toHaveURL(/\/dashboard$/);
}

/** Unique suffix so tests can run repeatedly against the same database. */
export const uid = () => `${Date.now().toString(36)}${Math.floor(Math.random() * 1e4)}`;

/** A valid, unique Mexican legal-entity RFC (3 letters + yymmdd + 3 chars). */
export const rfc = () => `EEE${String(Math.floor(Math.random() * 1e6)).padStart(6, '0')}A${Math.floor(Math.random() * 90 + 10)}`;

/** Picks an option of a select or searchable combobox by its accessible name. */
export async function choose(page: Page, field: string | RegExp, option: string | RegExp) {
    await page.getByRole('combobox', { name: field }).click();
    await page.getByRole('option', { name: option }).first().click();
}
