import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { Alert } from '../../Service/alert';
import { environment } from '../../../environments/environment';
import { GestionUsuariosComponent } from './gestion-usuarios.component';

describe('GestionUsuariosComponent', () => {
  let component: GestionUsuariosComponent;
  let fixture: ComponentFixture<GestionUsuariosComponent>;
  let httpMock: HttpTestingController;
  let alertService: Alert;
  const base = `${environment.apiBaseUrl}/usuarios`;

  const flushInicial = () => {
    httpMock.expectOne(base).flush([
      {
        id_usuario: 1,
        username: 'admin',
        nombre: 'Administrador',
        correo: 'admin@example.com',
        estado: 'Activo',
        id_rol: 1,
        rol: { id_rol: 1, nombre: 'Administrador' },
      },
    ]);
    httpMock.expectOne(`${base}/roles`).flush([
      { id_rol: 1, nombre: 'Administrador' },
      { id_rol: 3, nombre: 'Empleado' },
    ]);
    fixture.detectChanges();
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [GestionUsuariosComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    fixture = TestBed.createComponent(GestionUsuariosComponent);
    component = fixture.componentInstance;
    httpMock = TestBed.inject(HttpTestingController);
    alertService = TestBed.inject(Alert);
    fixture.detectChanges();
  });

  afterEach(() => {
    httpMock.verify();
    vi.restoreAllMocks();
  });

  it('carga usuarios y roles (sin Administrador para admin de tenant), y filtra por texto', () => {
    flushInicial();
    expect(component.usuarios().length).toBe(1);
    expect(component.roles().length).toBe(1);
    expect(component.roles()[0]?.nombre).toBe('Empleado');

    component.filtroTexto.set('no-existe');
    expect(component.usuariosFiltrados().length).toBe(0);
    component.filtroTexto.set('admin');
    expect(component.usuariosFiltrados().length).toBe(1);
  });

  it('valida campos obligatorios antes de crear un usuario', () => {
    flushInicial();
    component.guardarUsuario();
    expect(alertService.alertas().at(-1)?.mensaje).toContain('completa los campos obligatorios');
    httpMock.expectNone(base);
  });

  it('crea un usuario y recarga la lista', () => {
    flushInicial();
    component.actualizarCampo('username', 'jperez');
    component.actualizarCampo('password', 'ClaveSegura1');
    component.actualizarCampo('correo', 'jperez@example.com');

    component.guardarUsuario();
    const post = httpMock.expectOne(base);
    expect(post.request.method).toBe('POST');
    expect(post.request.body.username).toBe('jperez');
    expect(post.request.body.id_rol).toBe(3);
    post.flush({});

    httpMock.expectOne(base).flush([]);
    fixture.detectChanges();
    expect(alertService.alertas().at(-1)?.mensaje).toContain('registrado exitosamente');
    expect(alertService.alertas().at(-1)?.tipo).toBe('success');
  });

  it('cambia el estado del usuario', () => {
    flushInicial();
    component.cambiarEstado(component.usuarios()[0]);
    const patch = httpMock.expectOne(`${base}/1/estado`);
    expect(patch.request.method).toBe('PATCH');
    expect(patch.request.body).toEqual({ estado: 'Bloqueado' });
    patch.flush({});
    expect(component.usuarios()[0].estado).toBe('Bloqueado');
  });

  it('solicita la nueva clave sin valor por defecto y aplica la política', () => {
    flushInicial();
    const promptSpy = vi.spyOn(window, 'prompt').mockReturnValue('ClaveSegura1');

    component.resetearPassword(component.usuarios()[0]);
    expect(promptSpy).toHaveBeenCalledWith(expect.stringContaining('mínimo 8'), '');
    const post = httpMock.expectOne(`${base}/1/reset-password`);
    expect(post.request.method).toBe('POST');
    expect(post.request.body).toEqual({ nuevaPassword: 'ClaveSegura1' });
    post.flush({});
  });

  it('muestra error de carga con opción de reintentar', () => {
    httpMock
      .expectOne(base)
      .flush({ mensaje: 'Fallo de red' }, { status: 500, statusText: 'Error' });
    httpMock.expectOne(`${base}/roles`).flush([]);
    fixture.detectChanges();

    expect(component.errorCarga()).toContain('Fallo de red');
    component.cargarUsuarios();
    httpMock.expectOne(base).flush([]);
    expect(component.errorCarga()).toBe('');
  });
});
