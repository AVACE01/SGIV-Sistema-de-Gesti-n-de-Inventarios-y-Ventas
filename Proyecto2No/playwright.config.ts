import { defineConfig, devices } from '@playwright/test';

const baseURL = process.env.E2E_BASE_URL ?? 'http://localhost:4200';

/**
 * E2E del SGIV. Requiere el backend en ejecución (por defecto
 * http://localhost:8080/Proyecto2No con perfil dev y un administrador
 * disponible vía E2E_ADMIN_USER / E2E_ADMIN_PASSWORD).
 * El frontend se levanta automáticamente con `npm start` si no está activo.
 */
export default defineConfig({
  testDir: './e2e',
  timeout: 45_000,
  expect: { timeout: 10_000 },
  fullyParallel: false,
  workers: 1,
  retries: process.env.CI ? 1 : 0,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: {
    baseURL,
    trace: 'on-first-retry',
    screenshot: 'only-on-failure',
    locale: 'es-ES',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
  webServer: process.env.E2E_NO_SERVER
    ? undefined
    : {
        command: 'npm start -- --port 4200',
        url: baseURL,
        reuseExistingServer: true,
        timeout: 120_000,
      },
});
