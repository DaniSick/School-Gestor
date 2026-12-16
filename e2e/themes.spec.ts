import { expect, test, type Page } from '@playwright/test';
import { login } from './helpers';

const background = (page: Page) => page.evaluate(() => getComputedStyle(document.body).backgroundColor);

async function chooseTheme(page: Page, name: string) {
    await page.getByRole('button', { name: 'Cambiar tema' }).click();
    await page.getByRole('menuitemradio', { name }).click();
}

test('the chosen theme repaints the app and survives signing in and reloading', async ({ page }) => {
    await page.goto('/login');
    const html = page.locator('html');
    await expect(html).toHaveAttribute('data-theme', 'lucido');

    const seen = new Set([await background(page)]);
    for (const [name, id] of [['Moderno', 'moderno'], ['Oscuro', 'oscuro']]) {
        await chooseTheme(page, name);
        await expect(html).toHaveAttribute('data-theme', id);
        seen.add(await background(page));
    }
    expect(seen.size).toBe(3);

    await login(page);
    await expect(html).toHaveAttribute('data-theme', 'oscuro');
    await page.reload();
    await expect(html).toHaveAttribute('data-theme', 'oscuro');

    await page.getByRole('button', { name: 'Cambiar tema' }).click();
    await expect(page.getByRole('menuitemradio', { name: 'Oscuro' })).toBeChecked();
});
