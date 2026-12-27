import { APIRequestContext, Page, expect } from '@playwright/test';

export const API_URL = process.env.E2E_API_URL ?? 'http://localhost:8080/Proyecto2No';
export const ADMIN_USER = process.env.E2E_ADMIN_USER ?? 'admin';
export const ADMIN_PASSWORD = process.env.E2E_ADMIN_PASSWORD ?? 'Admin123!';

export function uniqueSuffix(): string {
  return `${Date.now()}-${Math.floor(Math.random() * 10_000)}`;
}

export async function apiLogin(
  request: APIRequestContext,
  username = ADMIN_USER,
  password = ADMIN_PASSWORD,
): Promise<string> {
  const res = await request.post(`${API_URL}/auth/login`, {
    data: { username, password },
  });
  expect(res.ok(), `Login API falló para ${username}: ${res.status()} ${await res.text()}`).toBe(
    true,
  );
  const body = (await res.json()) as { token: string };
  return body.token;
}

export async function apiCreateTipo(
  request: APIRequestContext,
  token: string,
  nombreTipo: string,
): Promise<{ idTipo: number; nombreTipo: string }> {
  const res = await request.post(`${API_URL}/tipos`, {
    headers: { Authorization: `Bearer ${token}` },
    data: { nombreTipo },
  });
  expect(res.ok(), `No se pudo crear tipo: ${res.status()} ${await res.text()}`).toBe(true);
  return (await res.json()) as { idTipo: number; nombreTipo: string };
}

export async function apiCreateProducto(
  request: APIRequestContext,
  token: string,
  data: {
    nombre: string;
    cantidad: number;
    precio: number;
    idTipo: { idTipo: number; nombreTipo: string };
  },
): Promise<{ idProducto: number; nombre: string }> {
  const res = await request.post(`${API_URL}/productos`, {
    headers: { Authorization: `Bearer ${token}` },
    data,
  });
  expect(res.ok(), `No se pudo crear producto: ${res.status()} ${await res.text()}`).toBe(true);
  return (await res.json()) as { idProducto: number; nombre: string };
}

export async function apiDeleteProducto(
  request: APIRequestContext,
  token: string,
  idProducto: number,
): Promise<void> {
  await request.delete(`${API_URL}/productos/${idProducto}`, {
    headers: { Authorization: `Bearer ${token}` },
  });
}

export async function registrarse(
  request: APIRequestContext,
  username: string,
  password: string,
  correo: string,
): Promise<void> {
  const res = await request.post(`${API_URL}/auth/register`, {
    data: {
      username,
      password,
      nombre: `E2E ${username}`,
      correo,
      telefono: `55${Math.floor(10_000_000 + Math.random() * 89_999_999)}`,
    },
  });
  expect(res.status(), `Registro falló: ${await res.text()}`).toBe(201);
}

export async function loginUI(page: Page, username: string, password: string): Promise<void> {
  await page.goto('/login');
  await page.getByLabel('Nombre de Usuario').fill(username);
  await page.getByLabel('Contraseña', { exact: true }).fill(password);
  await page.getByRole('button', { name: 'Entrar' }).click();
  await expect(page).not.toHaveURL(/\/login$/);
}
