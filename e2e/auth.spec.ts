import { expect, test } from '@playwright/test';
import { ADMIN, login, uid } from './helpers';

test('guests are sent to the login page', async ({ page }) => {
    await page.goto('/empresas');
    await expect(page).toHaveURL(/\/login$/);
});

test('wrong credentials show an error', async ({ page }) => {
    await page.goto('/login');
    await page.getByLabel('Correo electrónico').fill(ADMIN.email);
    await page.getByLabel('Contraseña', { exact: true }).fill('wrong-password');
    await page.getByRole('button', { name: 'Entrar' }).click();
    await expect(page.getByText('Credenciales incorrectas.')).toBeVisible();
});

test('sign-in and sign-up link to each other and passwords can be revealed', async ({ page }) => {
    await page.goto('/login');
    await page.getByRole('link', { name: 'Regístrate' }).click();
    await expect(page.getByRole('heading', { name: 'Crear cuenta' })).toBeVisible();
    await page.getByRole('link', { name: 'Inicia sesión' }).click();
    await expect(page.getByRole('heading', { name: 'Iniciar sesión' })).toBeVisible();

    const password = page.getByLabel('Contraseña', { exact: true });
    await expect(password).toHaveAttribute('type', 'password');
    await page.getByRole('button', { name: 'Mostrar contraseña' }).click();
    await expect(password).toHaveAttribute('type', 'text');
});

test('a new user can register and then sign in', async ({ page }) => {
    const email = `e2e-${uid()}@example.com`;
    await page.goto('/register');
    await page.getByLabel('Nombre(s)').fill('Ana');
    await page.getByLabel('Primer apellido').fill('López');
    await page.getByLabel('Segundo apellido').fill('Ruiz');
    await page.getByLabel('Correo electrónico').fill(email);
    await page.getByLabel('Contraseña', { exact: true }).fill('secret-pass-123');
    await page.getByLabel('Confirmar contraseña').fill('secret-pass-123');
    await page.getByRole('button', { name: 'Registrarme' }).click();

    await expect(page).toHaveURL(/\/login$/);
    await expect(page.getByText('Usuario registrado con éxito')).toBeVisible();
    await login(page, email, 'secret-pass-123');
});

test('user can sign out', async ({ page }) => {
    await login(page);
    await page.getByRole('button', { name: 'Cerrar sesión' }).click();
    await expect(page).toHaveURL(/\/login$/);
});
