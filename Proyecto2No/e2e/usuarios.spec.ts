import { expect, test } from '@playwright/test';
import { ADMIN_PASSWORD, ADMIN_USER, loginUI, uniqueSuffix } from './helpers';

test.describe('Gestión de usuarios', () => {
  test('crea un usuario, lo bloquea y restablece su contraseña', async ({ page }) => {
    const suffix = uniqueSuffix();
    const username = `ui${suffix}`.replace(/[^a-zA-Z0-9]/g, '').slice(0, 30);
    const correo = `${username}@example.com`;

    await loginUI(page, ADMIN_USER, ADMIN_PASSWORD);
    await page.goto('/admin/gestion-usuarios');

    await page.getByRole('button', { name: 'Nuevo Usuario' }).click();
    await page.getByLabel('Nombre de Usuario *').fill(username);
    await page.getByLabel('Contraseña *').fill('ClaveSegura1');
    await page.getByLabel('Correo Electrónico *').fill(correo);
    await page.getByRole('button', { name: 'Guardar Usuario' }).click();

    const fila = page.locator('tbody tr', { hasText: username });
    await expect(fila).toBeVisible();

    // Bloquear
    await fila.getByRole('button', { name: new RegExp(`Bloquear usuario ${username}`) }).click();
    await expect(fila).toContainText('Bloqueado');

    // Restablecer contraseña (prompt con política visible)
    page.once('dialog', async (dialog) => {
      expect(dialog.message()).toContain('mínimo 8 caracteres');
      await dialog.accept('NuevaClave1');
    });
    await fila
      .getByRole('button', { name: new RegExp(`Restablecer contraseña de ${username}`) })
      .click();
    await expect(
      page.getByRole('alert').filter({ hasText: 'Contraseña actualizada' }),
    ).toBeVisible();
  });
});
