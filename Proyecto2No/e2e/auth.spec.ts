import { expect, test } from '@playwright/test';
import {
  ADMIN_PASSWORD,
  ADMIN_USER,
  API_URL,
  apiLogin,
  loginUI,
  registrarse,
  uniqueSuffix,
} from './helpers';

test.describe('Autenticación', () => {
  test('muestra error con credenciales inválidas', async ({ page }) => {
    await page.goto('/login');
    await page.getByLabel('Nombre de Usuario').fill('usuario-inexistente');
    await page.getByLabel('Contraseña', { exact: true }).fill('ClaveIncorrecta1');
    await page.getByRole('button', { name: 'Entrar' }).click();

    await expect(page.getByRole('alert')).toBeVisible();
    await expect(page).toHaveURL(/\/login$/);
  });

  test('inicia sesión como administrador y cierra sesión', async ({ page }) => {
    await loginUI(page, ADMIN_USER, ADMIN_PASSWORD);
    await expect(page.getByRole('button', { name: 'Cerrar sesión' })).toBeVisible();

    await page.getByRole('button', { name: 'Cerrar sesión' }).click();
    await expect(page).toHaveURL(/\/login$/);
    const sesion = await page.evaluate(() => sessionStorage.getItem('auth_session'));
    expect(sesion).toBeNull();
  });

  test('un administrador recién registrado accede al catálogo', async ({ page, request }) => {
    const suffix = uniqueSuffix();
    const username = `adm${suffix}`.replace(/[^a-zA-Z0-9]/g, '').slice(0, 40);
    await registrarse(request, username, 'ClaveSegura1', `${username}@example.com`);

    await loginUI(page, username, 'ClaveSegura1');
    await expect(page).toHaveURL(/\/listar$/);
    await expect(page.getByRole('heading', { name: 'Catálogo de Productos' })).toBeVisible();
  });

  test('un empleado creado por el administrador accede a ventas', async ({ page, request }) => {
    const suffix = uniqueSuffix();
    const username = `emp${suffix}`.replace(/[^a-zA-Z0-9]/g, '').slice(0, 40);
    const token = await apiLogin(request);
    const res = await request.post(`${API_URL}/usuarios`, {
      headers: { Authorization: `Bearer ${token}` },
      data: {
        username,
        password: 'ClaveSegura1',
        nombre: `Empleado ${username}`,
        correo: `${username}@example.com`,
        telefono: `55${Math.floor(10_000_000 + Math.random() * 89_999_999)}`,
        id_rol: 3,
        estado: 'Activo',
      },
    });
    expect(res.status(), `No se pudo crear empleado: ${await res.text()}`).toBe(201);

    await loginUI(page, username, 'ClaveSegura1');
    await expect(page).toHaveURL(/\/ventas$/);
    await expect(page.getByRole('heading', { name: 'Módulo de Ventas' })).toBeVisible();
  });
});
