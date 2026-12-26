import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { environment } from '../../environments/environment';
import { AUTH_TOKEN_KEY, AUTH_USER_KEY } from '../Service/auth.service';
import { authInterceptor } from './auth.interceptor';

describe('authInterceptor', () => {
  const apiUrl = `${environment.apiBaseUrl}/productos`;
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let router: Router;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
  });

  afterEach(() => {
    httpMock.verify();
    sessionStorage.clear();
  });

  it('adjunta Authorization Bearer con el token de sessionStorage', () => {
    sessionStorage.setItem(AUTH_TOKEN_KEY, 'jwt-de-prueba');

    http.get(apiUrl).subscribe();
    const req = httpMock.expectOne(apiUrl);

    expect(req.request.headers.get('Authorization')).toBe('Bearer jwt-de-prueba');
    req.flush([]);
  });

  it('no adjunta Authorization si no hay token', () => {
    http.get(apiUrl).subscribe();
    const req = httpMock.expectOne(apiUrl);

    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush([]);
  });

  it('no envía el token a URLs externas al backend', () => {
    sessionStorage.setItem(AUTH_TOKEN_KEY, 'jwt-de-prueba');

    const externa = 'https://otro.example.com/datos';
    http.get(externa).subscribe();
    const req = httpMock.expectOne(externa);

    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush({});
  });

  it('ante un 401 limpia la sesión y navega a /login', () => {
    sessionStorage.setItem(AUTH_TOKEN_KEY, 'jwt-de-prueba');
    sessionStorage.setItem(AUTH_USER_KEY, JSON.stringify({ username: 'ana' }));
    const navigateSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    http.get(apiUrl).subscribe({ error: () => undefined });
    const req = httpMock.expectOne(apiUrl);
    req.flush({ mensaje: 'No autorizado' }, { status: 401, statusText: 'Unauthorized' });

    expect(sessionStorage.getItem(AUTH_TOKEN_KEY)).toBeNull();
    expect(sessionStorage.getItem(AUTH_USER_KEY)).toBeNull();
    expect(navigateSpy).toHaveBeenCalledWith(['/login']);
  });

  it('no redirige en un 401 del login (credenciales incorrectas)', () => {
    const navigateSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    const loginUrl = `${environment.apiBaseUrl}/auth/login`;

    http.post(loginUrl, { username: 'ana', password: 'mal' }).subscribe({
      error: () => undefined,
    });
    const req = httpMock.expectOne(loginUrl);
    req.flush({ mensaje: 'Credenciales incorrectas' }, { status: 401, statusText: 'Unauthorized' });

    expect(navigateSpy).not.toHaveBeenCalled();
  });
});
