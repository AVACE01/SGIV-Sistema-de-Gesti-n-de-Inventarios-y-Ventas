import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { Alert } from './alert';

import { environment } from '../../environments/environment';
import { Usuario } from '../modelo/usuario';
import {
  AUTH_SESSION_KEY,
  AuthService,
  leerSesionGuardada,
  leerTokenGuardado,
  limpiarSesionGuardada,
} from './auth.service';

describe('AuthService', () => {
  let service: AuthService;
  let httpMock: HttpTestingController;
  const url = `${environment.apiBaseUrl}/auth`;

  const sesion = (idRol: number, extra: Partial<Usuario> = {}): Usuario => ({
    username: 'ana',
    nombre: 'Ana',
    id_rol: idRol,
    token: 'jwt-123',
    ...extra,
  });

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    service = TestBed.inject(AuthService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    service.detenerMonitoreoInactividad();
    httpMock.verify();
    sessionStorage.clear();
  });

  it('expone las operaciones HTTP contra /auth', () => {
    service.login({ username: 'ana', password: 'ClaveSegura1' }).subscribe();
    httpMock.expectOne(`${url}/login`).flush({ ...sesion(1) });

    service.register({ username: 'ana', nombre: 'Ana', password: 'ClaveSegura1' }).subscribe();
    httpMock.expectOne(`${url}/register`).flush({ ...sesion(3) });

    service.solicitarCodigo('ana@example.com').subscribe();
    httpMock.expectOne(`${url}/solicitar-codigo`).flush({ mensaje: 'ok' });

    service.validarCodigo('ana@example.com', '123456').subscribe();
    httpMock.expectOne(`${url}/validar-codigo`).flush({ mensaje: 'ok' });

    service.restablecerPassword('ana@example.com', '123456', 'NuevaClave1').subscribe();
    httpMock.expectOne(`${url}/restablecer-password`).flush({ mensaje: 'ok' });

    service.cambiarPassword('ana@example.com', 'NuevaClave1').subscribe();
    httpMock.expectOne(`${url}/recuperar-password`).flush({ mensaje: 'ok' });
  });

  it('guarda la sesión en una única clave sin la contraseña', () => {
    service.guardarSesion(sesion(1, { password: 'secreta' }));

    expect(sessionStorage.getItem('auth_token')).toBeNull();
    expect(sessionStorage.getItem('usuario_actual')).toBeNull();
    const raw = sessionStorage.getItem(AUTH_SESSION_KEY);
    expect(raw).not.toBeNull();
    expect(raw).not.toContain('secreta');
    expect(leerTokenGuardado()).toBe('jwt-123');
    expect(leerSesionGuardada()?.username).toBe('ana');
    expect(service.isAutenticado()).toBe(true);
    service.detenerMonitoreoInactividad();
  });

  it('tolera sesión ausente o JSON corrupto', () => {
    expect(leerSesionGuardada()).toBeNull();
    expect(leerTokenGuardado()).toBeNull();
    sessionStorage.setItem(AUTH_SESSION_KEY, '{no-json');
    expect(leerSesionGuardada()).toBeNull();
    limpiarSesionGuardada();
    expect(sessionStorage.getItem(AUTH_SESSION_KEY)).toBeNull();
  });

  it('resuelve rol y permisos de navegación a partir de la sesión', () => {
    service.guardarSesion(sesion(1));
    expect(service.esAdmin()).toBe(true);
    expect(service.obtenerIdRol()).toBe(1);
    expect(service.puedeVerProductos()).toBe(true);
    expect(service.puedeVerTipos()).toBe(true);
    expect(service.puedeVerVentas()).toBe(true);

    service.guardarSesion(sesion(2));
    expect(service.esAdmin()).toBe(false);
    expect(service.puedeVerProductos()).toBe(true);

    service.guardarSesion(sesion(3));
    expect(service.puedeVerProductos()).toBe(false);
    expect(service.puedeVerTipos()).toBe(false);
    expect(service.puedeVerVentas()).toBe(true);

    service.guardarSesion({ username: 'x', nombre: 'X' });
    expect(service.obtenerIdRol()).toBe(3);
    expect(service.esAdmin()).toBe(false);
    service.detenerMonitoreoInactividad();
  });

  it('cerrarSesion limpia la sesión y navega a /login', () => {
    const router = TestBed.inject(Router);
    const navigateSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    const alertService = TestBed.inject(Alert);

    service.guardarSesion(sesion(1));
    service.cerrarSesion('Sesión expirada');

    expect(sessionStorage.getItem(AUTH_SESSION_KEY)).toBeNull();
    expect(service.isAutenticado()).toBe(false);
    expect(navigateSpy).toHaveBeenCalledWith(['/login']);
    expect(alertService.alertas().length).toBe(1);
    alertService.cerrarTodas();
    service.detenerMonitoreoInactividad();
  });
});
