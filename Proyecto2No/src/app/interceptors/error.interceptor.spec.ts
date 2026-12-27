import {
  HttpClient,
  HttpErrorResponse,
  provideHttpClient,
  withInterceptors,
} from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { environment } from '../../environments/environment';
import { Alert } from '../Service/alert';
import { errorInterceptor, mensajeDeError } from './error.interceptor';

describe('errorInterceptor', () => {
  const apiUrl = `${environment.apiBaseUrl}/productos`;
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let alertService: Alert;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([errorInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
    alertService = TestBed.inject(Alert);
    alertService.cerrarTodas();
  });

  afterEach(() => {
    httpMock.verify();
    alertService.cerrarTodas();
  });

  it('mensajeDeError traduce errores de red, 4xx y 5xx a mensajes legibles', () => {
    const red = new HttpErrorResponse({ status: 0 });
    const prohibido = new HttpErrorResponse({ status: 403 });
    const noExiste = new HttpErrorResponse({ status: 404 });
    const limite = new HttpErrorResponse({ status: 429 });
    const servidor = new HttpErrorResponse({ status: 500 });
    const backend = new HttpErrorResponse({ status: 400, error: { mensaje: 'Dato inválido' } });

    expect(mensajeDeError(red)).toContain('conectar');
    expect(mensajeDeError(prohibido)).toContain('permisos');
    expect(mensajeDeError(noExiste)).toContain('no existe');
    expect(mensajeDeError(limite)).toContain('Demasiadas');
    expect(mensajeDeError(servidor)).toContain('intern');
    expect(mensajeDeError(backend)).toBe('Dato inválido');
    expect(mensajeDeError('otro', 'Fallback')).toBe('Fallback');
  });

  it('agrega mensajeUsuario a los errores HTTP y muestra alerta global en 5xx', () => {
    let recibido: unknown;
    http.get(apiUrl).subscribe({ error: (err) => (recibido = err) });

    httpMock
      .expectOne(apiUrl)
      .flush({ mensaje: 'Falla interna' }, { status: 500, statusText: 'Server Error' });

    expect((recibido as { mensajeUsuario?: string }).mensajeUsuario).toBe('Falla interna');
    expect(alertService.alertas().length).toBe(1);
    expect(alertService.alertas()[0].tipo).toBe('danger');
  });

  it('no muestra alerta global en errores 4xx de negocio del API', () => {
    http.get(apiUrl).subscribe({ error: () => undefined });

    httpMock
      .expectOne(apiUrl)
      .flush({ mensaje: 'No encontrado' }, { status: 404, statusText: 'Not Found' });

    expect(alertService.alertas().length).toBe(0);
  });
});
