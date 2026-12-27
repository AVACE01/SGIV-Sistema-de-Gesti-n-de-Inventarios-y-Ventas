import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { environment } from '../../environments/environment';
import { AUTH_SESSION_KEY, AuthService } from '../Service/auth.service';
import { LoginComponent } from './login';

describe('LoginComponent', () => {
  let component: LoginComponent;
  let fixture: ComponentFixture<LoginComponent>;
  let httpMock: HttpTestingController;
  let authService: AuthService;

  beforeEach(async () => {
    sessionStorage.clear();
    await TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(LoginComponent);
    component = fixture.componentInstance;
    httpMock = TestBed.inject(HttpTestingController);
    authService = TestBed.inject(AuthService);
    fixture.detectChanges();
  });

  afterEach(() => {
    authService.detenerMonitoreoInactividad();
    httpMock.verify();
    sessionStorage.clear();
  });

  it('inicia en modo login y cambia de modo limpiando mensajes', () => {
    expect(component.modo()).toBe('login');
    component.errorMensaje.set('Error previo');
    component.cambiarModo('recuperar');
    expect(component.modo()).toBe('recuperar');
    expect(component.errorMensaje()).toBe('');
  });

  it('valida campos vacíos y no llama al backend', () => {
    component.onLogin();
    expect(component.errorMensaje()).toContain('usuario y contraseña');
    httpMock.expectNone(`${environment.apiBaseUrl}/auth/login`);
  });

  it('inicia sesión, guarda el JWT y navega según el rol', () => {
    const router = TestBed.inject(Router);
    const navigateSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    component.username.set('admin');
    component.password.set('ClaveSegura1');

    component.onLogin();
    const req = httpMock.expectOne(`${environment.apiBaseUrl}/auth/login`);
    expect(req.request.method).toBe('POST');
    req.flush({ username: 'admin', nombre: 'Admin', id_rol: 1, token: 'jwt-abc' });

    expect(sessionStorage.getItem(AUTH_SESSION_KEY)).toContain('jwt-abc');
    expect(component.loading()).toBe(false);
    expect(navigateSpy).toHaveBeenCalledWith(['/listar']);
    authService.detenerMonitoreoInactividad();
  });

  it('muestra el mensaje del backend cuando el login falla', () => {
    component.username.set('admin');
    component.password.set('mal');
    component.onLogin();
    httpMock
      .expectOne(`${environment.apiBaseUrl}/auth/login`)
      .flush({ mensaje: 'Credenciales incorrectas' }, { status: 401, statusText: 'Unauthorized' });

    expect(component.loading()).toBe(false);
    expect(component.errorMensaje()).toBe('Credenciales incorrectas');
  });

  it('valida coincidencia de contraseñas en el flujo de recuperación', () => {
    component.cambiarModo('recuperar');
    component.contacto.set('ana@example.com');
    component.onEnviarCodigo();
    httpMock
      .expectOne(`${environment.apiBaseUrl}/auth/solicitar-codigo`)
      .flush({ mensaje: 'Código enviado' });
    expect(component.codigoEnviado()).toBe(true);

    component.codigo.set('123456');
    component.onValidarCodigo();
    httpMock
      .expectOne(`${environment.apiBaseUrl}/auth/validar-codigo`)
      .flush({ mensaje: 'Código válido' });
    expect(component.codigoValidado()).toBe(true);

    component.nuevaPassword.set('ClaveSegura1');
    component.confirmarPassword.set('OtraClave1');
    component.onRestablecerPassword();
    expect(component.errorMensaje()).toContain('no coinciden');
  });
});
