import { expect, test } from '@playwright/test';
import {
  API_URL,
  apiCreateProducto,
  apiCreateTipo,
  apiLogin,
  registrarse,
  uniqueSuffix,
} from './helpers';

test.describe('Aislamiento multi-tenant y soft delete (ADR-0014 / ADR-0015)', () => {
  test('negocio B no ve ni modifica datos de negocio A y el historial conserva snapshot', async ({
    request,
  }) => {
    const suf = uniqueSuffix();
    const userA = `tenantA_${suf}`;
    const userB = `tenantB_${suf}`;
    const pass = 'ClaveSegura1';

    await registrarse(request, userA, pass, `${userA}@example.com`);
    await registrarse(request, userB, pass, `${userB}@example.com`);

    const tokenA = await apiLogin(request, userA, pass);
    const tokenB = await apiLogin(request, userB, pass);

    // Negocio A crea tipo y producto
    const tipoA = await apiCreateTipo(request, tokenA, `TipoA_${suf}`);
    const prodA = await apiCreateProducto(request, tokenA, {
      nombre: `ProductoA_${suf}`,
      cantidad: 5,
      precio: 12,
      idTipo: tipoA,
    });

    // Negocio B no puede leer ni borrar recursos de A (404)
    const getProdB = await request.get(`${API_URL}/productos/${prodA.idProducto}`, {
      headers: { Authorization: `Bearer ${tokenB}` },
    });
    expect(getProdB.status()).toBe(404);

    const delProdB = await request.delete(`${API_URL}/productos/${prodA.idProducto}`, {
      headers: { Authorization: `Bearer ${tokenB}` },
    });
    expect(delProdB.status()).toBe(404);

    // Admin A no puede crear otro Administrador
    const crearOtroAdmin = await request.post(`${API_URL}/usuarios`, {
      headers: { Authorization: `Bearer ${tokenA}` },
      data: {
        username: `otroAdmin_${suf}`,
        password: pass,
        nombre: 'Otro Admin',
        correo: `otro_${suf}@example.com`,
        id_rol: 1,
        estado: 'Activo',
      },
    });
    expect(crearOtroAdmin.status()).toBe(400);

    // Venta en A + soft delete del producto conserva nombreProducto
    const ventaRes = await request.post(`${API_URL}/ventas`, {
      headers: { Authorization: `Bearer ${tokenA}` },
      data: {
        usuarioId: 999,
        detalles: [{ idProducto: prodA.idProducto, cantidad: 1, precio: 12 }],
      },
    });
    expect(ventaRes.status()).toBe(201);
    const venta = (await ventaRes.json()) as {
      id: number;
      detalles: { nombreProducto: string }[];
    };
    expect(venta.detalles[0]?.nombreProducto).toBe(`ProductoA_${suf}`);

    const delProdA = await request.delete(`${API_URL}/productos/${prodA.idProducto}`, {
      headers: { Authorization: `Bearer ${tokenA}` },
    });
    expect(delProdA.ok()).toBe(true);

    const ventaHist = await request.get(`${API_URL}/ventas/${venta.id}`, {
      headers: { Authorization: `Bearer ${tokenA}` },
    });
    expect(ventaHist.ok()).toBe(true);
    const ventaHistBody = (await ventaHist.json()) as {
      detalles: { nombreProducto: string }[];
    };
    expect(ventaHistBody.detalles[0]?.nombreProducto).toBe(`ProductoA_${suf}`);
  });
});
