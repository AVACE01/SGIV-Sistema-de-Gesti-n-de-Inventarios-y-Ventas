import { expect, test } from '@playwright/test';
import {
  ADMIN_PASSWORD,
  ADMIN_USER,
  API_URL,
  apiCreateProducto,
  apiCreateTipo,
  apiLogin,
  loginUI,
  uniqueSuffix,
} from './helpers';

test.describe('Flujo de ventas', () => {
  test('agrega un producto del inventario y registra la venta', async ({ page, request }) => {
    const token = await apiLogin(request);
    const suffix = uniqueSuffix();
    const tipo = await apiCreateTipo(request, token, `VentaTipo ${suffix}`);
    const nombre = `VentaProd ${suffix}`.slice(0, 40);
    const producto = await apiCreateProducto(request, token, {
      nombre,
      cantidad: 5,
      precio: 12.5,
      idTipo: tipo,
    });
    let ventaId: number | null = null;

    try {
      await loginUI(page, ADMIN_USER, ADMIN_PASSWORD);
      await page.goto('/ventas');

      const fila = page.locator('tbody tr', { hasText: nombre });
      await expect(fila).toBeVisible();
      await fila.getByLabel(`Cantidad a vender de ${nombre}`).fill('2');
      await fila.getByRole('button', { name: 'Agregar' }).click();

      const filaVenta = page
        .locator('.card', { hasText: 'Tabla Principal de Productos Seleccionados' })
        .locator('tbody tr', { hasText: nombre });
      await expect(filaVenta).toContainText('2 uds.');
      await expect(page.getByText('$25.00').first()).toBeVisible();

      await page.getByRole('button', { name: 'Registrar Venta' }).click();
      const alerta = page.getByRole('alert').filter({ hasText: 'registrada exitosamente' });
      await expect(alerta).toBeVisible();
      const texto = await alerta.textContent();
      ventaId = Number(texto?.match(/Venta #(\d+)/)?.[1] ?? NaN) || null;

      // El stock del catálogo se actualiza tras la venta (5 - 2 = 3)
      const filaActualizada = page.locator('tbody tr', { hasText: nombre }).first();
      await expect(filaActualizada).toContainText('3 unidades');

      // Ver detalle desde el historial
      await page
        .locator('tbody tr', { hasText: `#${ventaId}` })
        .getByRole('button', { name: 'Ver Detalle' })
        .click();
      const dialogo = page.getByRole('dialog');
      await expect(dialogo).toBeVisible();
      await dialogo.getByRole('button', { name: 'Cerrar' }).last().click();
      await expect(dialogo).toHaveCount(0);
    } finally {
      if (ventaId) {
        await request.delete(`${API_URL}/ventas/${ventaId}`, {
          headers: { Authorization: `Bearer ${token}` },
        });
      }
      await request.delete(`${API_URL}/productos/${producto.idProducto}`, {
        headers: { Authorization: `Bearer ${token}` },
      });
    }
  });
});
