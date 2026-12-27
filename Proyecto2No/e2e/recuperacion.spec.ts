import { expect, test } from '@playwright/test';
import { registrarse, uniqueSuffix } from './helpers';

test.describe('Recuperación de contraseña', () => {
  test('solicita el código y valida el paso 1 del flujo', async ({ page, request }) => {
    const suffix = uniqueSuffix();
    const username = `rec${suffix}`.replace(/[^a-zA-Z0-9]/g, '').slice(0, 30);
    const correo = `${username}@example.com`;
    await registrarse(request, username, 'ClaveSegura1', correo);

    await page.goto('/login');
    await page.getByRole('button', { name: '¿Olvidaste tu contraseña?' }).click();
    await page.getByLabel('Correo o Teléfono Registrado').fill(correo);
    await page.getByRole('button', { name: 'Enviar código' }).click();

    await expect(page.getByText('Hemos enviado un código a:')).toBeVisible();
    const codigo = page.getByLabel('Código de Validación (6 dígitos)');
    await expect(codigo).toBeVisible();

    const codigoReal = process.env.E2E_RECOVERY_CODE;
    if (codigoReal) {
      await codigo.fill(codigoReal);
      await page.getByRole('button', { name: 'Validar código' }).click();
      await expect(page.getByText('Paso 2: Nueva Contraseña')).toBeVisible();
      await page.getByLabel('Nueva Contraseña').fill('NuevaClave1');
      await page.getByLabel('Confirmar Nueva Contraseña').fill('NuevaClave1');
      await page.getByRole('button', { name: 'Restablecer Contraseña' }).click();
      await expect(page.getByRole('status').filter({ hasText: 'actualizada' })).toBeVisible();
    } else {
      await codigo.fill('000000');
      await page.getByRole('button', { name: 'Validar código' }).click();
      await expect(page.getByRole('alert')).toBeVisible();
    }
  });
});
