import { expect, test } from '@playwright/test';
import {
  ADMIN_PASSWORD,
  ADMIN_USER,
  apiCreateTipo,
  apiLogin,
  loginUI,
  uniqueSuffix,
} from './helpers';

test.describe('CRUD de productos', () => {
  test('crea, edita y elimina un producto desde la interfaz', async ({ page, request }) => {
    const token = await apiLogin(request);
    const suffix = uniqueSuffix();
    const tipo = await apiCreateTipo(request, token, `Tipo ${suffix}`);
    const nombre = `Prod${suffix}`.slice(0, 40);

    await loginUI(page, ADMIN_USER, ADMIN_PASSWORD);

    // Crear
    await page.goto('/add');
    await page.getByLabel('Nombre del Producto').fill(nombre);
    await page.getByLabel('Cantidad / Stock').fill('7');
    await page.getByLabel('Precio').fill('19.5');
    await page.getByLabel('Tipo de Producto').selectOption({ label: tipo.nombreTipo });
    await page.getByRole('button', { name: 'Guardar Producto' }).click();

    await expect(page).toHaveURL(/\/listar$/);
    const fila = page.locator('tbody tr', { hasText: nombre });
    await expect(fila).toBeVisible();

    // Leer / Editar
    await fila.getByRole('button', { name: 'Editar' }).click();
    await expect(page).toHaveURL(/\/edit$/);
    const cantidadInput = page.getByLabel('Cantidad / Stock');
    await expect(cantidadInput).toHaveValue('7');
    await cantidadInput.fill('9');
    await page.getByRole('button', { name: 'Guardar Cambios' }).click();
    await expect(page).toHaveURL(/\/listar$/);
    await expect(page.locator('tbody tr', { hasText: nombre })).toContainText('9 unidades');

    // Eliminar con confirmación accesible
    await page
      .locator('tbody tr', { hasText: nombre })
      .getByRole('button', { name: 'Eliminar' })
      .click();
    const dialogo = page.getByRole('dialog');
    await expect(dialogo).toBeVisible();
    await dialogo.getByRole('button', { name: 'Eliminar', exact: true }).click();
    await expect(page.locator('tbody tr', { hasText: nombre })).toHaveCount(0);
  });

  test('crea un tipo de producto desde la interfaz', async ({ page }) => {
    const suffix = uniqueSuffix();
    const nombreTipo = `Tipo UI ${suffix}`.slice(0, 50);

    await loginUI(page, ADMIN_USER, ADMIN_PASSWORD);
    await page.goto('/tipos/add');
    await page.getByLabel('Nombre del Tipo').fill(nombreTipo);
    await page.getByRole('button', { name: 'Guardar' }).click();

    await expect(page).toHaveURL(/\/tipos\/listar$/);
    await expect(page.locator('tbody tr', { hasText: nombreTipo })).toBeVisible();
  });
});
