import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';

import { AuthService } from '../Service/auth.service';
import { adminGuard } from './admin.guard';
import { authGuard } from './auth.guard';
import { productosGuard } from './productos.guard';
import { tiposGuard } from './tipos.guard';

describe('guards de rutas', () => {
  let auth: {
    isAutenticado: ReturnType<typeof vi.fn>;
    esAdmin: ReturnType<typeof vi.fn>;
    puedeVerProductos: ReturnType<typeof vi.fn>;
    puedeVerTipos: ReturnType<typeof vi.fn>;
  };
  let router: { navigate: ReturnType<typeof vi.fn> };

  beforeEach(() => {
    auth = {
      isAutenticado: vi.fn(),
      esAdmin: vi.fn(),
      puedeVerProductos: vi.fn(),
      puedeVerTipos: vi.fn(),
    };
    router = { navigate: vi.fn() };
    TestBed.configureTestingModule({
      providers: [
        { provide: AuthService, useValue: auth },
        { provide: Router, useValue: router },
      ],
    });
  });

  const ejecutar = (guard: typeof authGuard) =>
    TestBed.runInInjectionContext(() => guard({} as never, {} as never));

  it('authGuard permite autenticados y redirige a /login al resto', () => {
    auth.isAutenticado.mockReturnValue(true);
    expect(ejecutar(authGuard)).toBe(true);
    expect(router.navigate).not.toHaveBeenCalled();

    auth.isAutenticado.mockReturnValue(false);
    expect(ejecutar(authGuard)).toBe(false);
    expect(router.navigate).toHaveBeenCalledWith(['/login']);
  });

  it('adminGuard solo permite administradores autenticados', () => {
    auth.isAutenticado.mockReturnValue(true);
    auth.esAdmin.mockReturnValue(true);
    expect(ejecutar(adminGuard)).toBe(true);

    auth.esAdmin.mockReturnValue(false);
    expect(ejecutar(adminGuard)).toBe(false);
    expect(router.navigate).toHaveBeenLastCalledWith(['/listar']);

    auth.isAutenticado.mockReturnValue(false);
    expect(ejecutar(adminGuard)).toBe(false);
    expect(router.navigate).toHaveBeenLastCalledWith(['/listar']);
  });

  it('productosGuard y tiposGuard redirigen a /ventas sin permiso', () => {
    auth.isAutenticado.mockReturnValue(true);
    auth.puedeVerProductos.mockReturnValue(true);
    auth.puedeVerTipos.mockReturnValue(true);
    expect(ejecutar(productosGuard)).toBe(true);
    expect(ejecutar(tiposGuard)).toBe(true);

    auth.puedeVerProductos.mockReturnValue(false);
    auth.puedeVerTipos.mockReturnValue(false);
    expect(ejecutar(productosGuard)).toBe(false);
    expect(router.navigate).toHaveBeenLastCalledWith(['/ventas']);
    expect(ejecutar(tiposGuard)).toBe(false);
    expect(router.navigate).toHaveBeenLastCalledWith(['/ventas']);
  });
});
