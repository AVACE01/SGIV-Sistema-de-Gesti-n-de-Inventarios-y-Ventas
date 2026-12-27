import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { environment } from '../../environments/environment';
import { ServiceUsuariosService } from './service-usuarios.service';

describe('ServiceUsuariosService', () => {
  let service: ServiceUsuariosService;
  let httpMock: HttpTestingController;
  const base = `${environment.apiBaseUrl}/usuarios`;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ServiceUsuariosService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('construye las peticiones de usuarios, roles, estado y reset', () => {
    service.getUsuarios().subscribe();
    const listar = httpMock.expectOne(base);
    expect(listar.request.method).toBe('GET');
    listar.flush([]);

    service.getRoles().subscribe();
    const roles = httpMock.expectOne(`${base}/roles`);
    expect(roles.request.method).toBe('GET');
    roles.flush([]);

    service.createUsuario({ username: 'ana', password: 'ClaveSegura1' }).subscribe();
    const crear = httpMock.expectOne(base);
    expect(crear.request.method).toBe('POST');
    expect(crear.request.body.username).toBe('ana');
    crear.flush({});

    service.bloquearUsuario(7, 'Bloqueado').subscribe();
    const estado = httpMock.expectOne(`${base}/7/estado`);
    expect(estado.request.method).toBe('PATCH');
    expect(estado.request.body).toEqual({ estado: 'Bloqueado' });
    estado.flush({});

    service.resetPassword(7, 'Temporal1').subscribe();
    const reset = httpMock.expectOne(`${base}/7/reset-password`);
    expect(reset.request.method).toBe('POST');
    expect(reset.request.body).toEqual({ nuevaPassword: 'Temporal1' });
    reset.flush({});

    service.deleteUsuario(7).subscribe();
    const eliminar = httpMock.expectOne(`${base}/7`);
    expect(eliminar.request.method).toBe('DELETE');
    eliminar.flush({});
  });
});
