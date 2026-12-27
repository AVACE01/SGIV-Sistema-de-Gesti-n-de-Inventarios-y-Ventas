import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { environment } from '../../../environments/environment';
import { MatrizPermisosComponent } from './matriz-permisos.component';

describe('MatrizPermisosComponent', () => {
  let component: MatrizPermisosComponent;
  let fixture: ComponentFixture<MatrizPermisosComponent>;
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [MatrizPermisosComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    fixture = TestBed.createComponent(MatrizPermisosComponent);
    component = fixture.componentInstance;
    httpMock = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => httpMock.verify());

  it('carga roles con permisos y resuelve la matriz por rol', () => {
    const req = httpMock.expectOne(`${environment.apiBaseUrl}/usuarios/roles`);
    req.flush([
      { id_rol: 1, nombre: 'Administrador', permisos: [{ nombreClave: 'ventas:ver' }] },
      { id_rol: 2, nombre: 'Supervisor', permisos: [] },
      { id_rol: 3, nombre: 'Empleado', permisos: [{ nombreClave: 'ventas:ver' }] },
    ]);
    fixture.detectChanges();

    expect(component.roles().length).toBe(3);
    expect(component.tienePermiso(1, 'ventas:ver')).toBe(true);
    expect(component.tienePermiso(2, 'ventas:ver')).toBe(false);
    expect(component.tienePermiso(3, 'ventas:ver')).toBe(true);
    expect(fixture.nativeElement.textContent).toContain('Administrador');
  });

  it('muestra error y permite reintentar la carga', () => {
    httpMock
      .expectOne(`${environment.apiBaseUrl}/usuarios/roles`)
      .flush({ mensaje: 'Fallo' }, { status: 500, statusText: 'Error' });
    fixture.detectChanges();

    expect(component.errorCarga()).toContain('No se pudieron cargar');
    const boton = fixture.nativeElement.querySelector('button') as HTMLButtonElement;
    boton.click();
    httpMock.expectOne(`${environment.apiBaseUrl}/usuarios/roles`).flush([]);
    expect(component.errorCarga()).toBe('');
  });
});
