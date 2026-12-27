import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { environment } from '../../environments/environment';
import { Producto } from '../modelo/productos';
import { Alert } from '../Service/alert';
import { AUTH_SESSION_KEY } from '../Service/auth.service';
import { VentasComponent } from './ventas.component';

describe('VentasComponent', () => {
  let component: VentasComponent;
  let fixture: ComponentFixture<VentasComponent>;
  let httpMock: HttpTestingController;
  let alertService: Alert;

  const producto = (id: number, nombre: string, cantidad: number, precio: number): Producto => ({
    idProducto: id,
    nombre,
    cantidad,
    precio,
    idTipo: null,
  });

  const flushInicial = (productos: Producto[]) => {
    httpMock.expectOne(`${environment.apiBaseUrl}/productos`).flush(productos);
    httpMock.expectOne(`${environment.apiBaseUrl}/ventas`).flush([]);
    fixture.detectChanges();
  };

  beforeEach(async () => {
    sessionStorage.clear();
    sessionStorage.setItem(
      AUTH_SESSION_KEY,
      JSON.stringify({ id_usuario: 3, username: 'ana', id_rol: 3, token: 'jwt' }),
    );
    await TestBed.configureTestingModule({
      imports: [VentasComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(VentasComponent);
    component = fixture.componentInstance;
    httpMock = TestBed.inject(HttpTestingController);
    alertService = TestBed.inject(Alert);
    fixture.detectChanges();
  });

  afterEach(() => {
    fixture.destroy();
    httpMock.verify();
    sessionStorage.clear();
  });

  it('carga catálogo e historial y calcula el total de la venta', () => {
    flushInicial([producto(1, 'Laptop', 5, 100), producto(2, 'Mouse', 3, 25)]);

    component.agregarProductoIndividual(component.productos()[0]);
    expect(component.productosVenta().length).toBe(1);
    expect(component.totalVenta()).toBe(100);

    component.agregarProductoIndividual(component.productos()[0]);
    expect(component.productosVenta()[0].cantidad).toBe(2);
    expect(component.totalVenta()).toBe(200);

    component.quitarProducto(0);
    expect(component.productosVenta().length).toBe(0);
    expect(component.totalVenta()).toBe(0);
  });

  it('evita vender más unidades que el stock disponible', () => {
    flushInicial([producto(1, 'Laptop', 3, 100)]);
    component.cantidadesSeleccion.update((c) => ({ ...c, 1: 5 }));
    component.agregarProductoIndividual(component.productos()[0]);

    expect(component.productosVenta().length).toBe(0);
    expect(alertService.alertas().at(-1)?.mensaje).toContain('Stock insuficiente');
    expect(alertService.alertas().at(-1)?.tipo).toBe('warning');
  });

  it('registra la venta con el usuario de la sesión y refresca datos', () => {
    flushInicial([producto(1, 'Laptop', 5, 100)]);
    component.agregarProductoIndividual(component.productos()[0]);

    component.guardarVenta();
    const post = httpMock.expectOne(`${environment.apiBaseUrl}/ventas`);
    expect(post.request.method).toBe('POST');
    expect(post.request.body).toEqual({
      usuarioId: 3,
      detalles: [{ idProducto: 1, cantidad: 1, precio: 100 }],
    });
    post.flush({ id: 9, total: 100 });

    // Refresca productos e historial tras registrar
    httpMock
      .expectOne(`${environment.apiBaseUrl}/productos`)
      .flush([producto(1, 'Laptop', 4, 100)]);
    httpMock.expectOne(`${environment.apiBaseUrl}/ventas`).flush([{ id: 9, total: 100 }]);
    expect(component.productosVenta().length).toBe(0);
    expect(component.ventas().length).toBe(1);
  });

  it('muestra estados de error si fallan las cargas', () => {
    httpMock
      .expectOne(`${environment.apiBaseUrl}/productos`)
      .flush({ mensaje: 'Sin conexión' }, { status: 500, statusText: 'Error' });
    httpMock
      .expectOne(`${environment.apiBaseUrl}/ventas`)
      .flush({ mensaje: 'Sin conexión' }, { status: 500, statusText: 'Error' });
    fixture.detectChanges();

    expect(component.errorProductos()).toContain('Sin conexión');
    expect(component.errorVentas()).toContain('Sin conexión');
  });

  it('abre y cierra el modal de detalle de venta', () => {
    flushInicial([]);
    component.verDetalleModal({ id: 1, total: 10, detalles: [] });
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('[role="dialog"]')).not.toBeNull();

    component.cerrarModal();
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('[role="dialog"]')).toBeNull();
  });
});
