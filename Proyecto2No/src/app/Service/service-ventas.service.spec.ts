import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { environment } from '../../environments/environment';
import { ServiceVentasService } from './service-ventas.service';

describe('ServiceVentasService', () => {
  let service: ServiceVentasService;
  let httpMock: HttpTestingController;
  const base = `${environment.apiBaseUrl}/ventas`;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ServiceVentasService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('lista, consulta, registra y elimina ventas en /ventas', () => {
    service.getVentas().subscribe();
    const listar = httpMock.expectOne(base);
    expect(listar.request.method).toBe('GET');
    listar.flush([]);

    service.getVentaId(12).subscribe();
    const obtener = httpMock.expectOne(`${base}/12`);
    expect(obtener.request.method).toBe('GET');
    obtener.flush({});

    const payload = {
      usuarioId: 3,
      detalles: [{ idProducto: 1, cantidad: 2, precio: 10 }],
    };
    service.registrarVenta(payload).subscribe();
    const registrar = httpMock.expectOne(base);
    expect(registrar.request.method).toBe('POST');
    expect(registrar.request.body).toEqual(payload);
    registrar.flush({});

    service.eliminarVenta(12).subscribe();
    const eliminar = httpMock.expectOne(`${base}/12`);
    expect(eliminar.request.method).toBe('DELETE');
    eliminar.flush({});
  });
});
