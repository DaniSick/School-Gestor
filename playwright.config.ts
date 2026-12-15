import { defineConfig, devices } from '@playwright/test';

/**
 * End-to-end tests against a running LedgerFlow stack (Docker Compose in CI, Sail locally).
 *   E2E_BASE_URL=http://localhost:8080 pnpm e2e
 */
export default defineConfig({
    testDir: './e2e',
    fullyParallel: false, // tests share one database
    workers: 1,
    retries: process.env.CI ? 1 : 0,
    forbidOnly: !!process.env.CI,
    reporter: process.env.CI ? [['list'], ['html', { open: 'never' }]] : 'list',
    use: {
        baseURL: process.env.E2E_BASE_URL ?? 'http://localhost:8080',
        trace: 'retain-on-failure',
        screenshot: 'only-on-failure',
        locale: 'es-MX',
    },
    projects: [
        { name: 'desktop', use: { ...devices['Desktop Chrome'] } },
        { name: 'mobile', use: { ...devices['Pixel 7'] }, testMatch: /navigation\.spec\.ts/ },
    ],
});
