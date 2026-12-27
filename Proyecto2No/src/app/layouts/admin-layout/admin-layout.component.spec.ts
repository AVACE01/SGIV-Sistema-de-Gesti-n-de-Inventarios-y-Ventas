import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { AUTH_SESSION_KEY, AuthService } from '../../Service/auth.service';
import { AdminLayoutComponent } from './admin-layout.component';

describe('AdminLayoutComponent', () => {
  let component: AdminLayoutComponent;
  let fixture: ComponentFixture<AdminLayoutComponent>;
  let authService: AuthService;

  beforeEach(async () => {
    sessionStorage.clear();
    sessionStorage.setItem(
      AUTH_SESSION_KEY,
      JSON.stringify({
        id_usuario: 1,
        username: 'admin',
        nombre: 'Administrador',
        id_rol: 1,
        rol: { id_rol: 1, nombre: 'Administrador' },
        token: 'jwt',
      }),
    );
    await TestBed.configureTestingModule({
      imports: [AdminLayoutComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(AdminLayoutComponent);
    component = fixture.componentInstance;
    authService = TestBed.inject(AuthService);
    fixture.detectChanges();
  });

  afterEach(() => {
    authService.detenerMonitoreoInactividad();
    sessionStorage.clear();
  });

  it('resuelve permisos de administrador desde la sesión', () => {
    expect(component.autenticado()).toBe(true);
    expect(component.esAdmin()).toBe(true);
    expect(component.puedeVerProductos()).toBe(true);
    expect(component.puedeVerTipos()).toBe(true);
    expect(component.puedeVerVentas()).toBe(true);
  });

  it('abre y cierra el menú móvil', () => {
    expect(component.menuAbierto()).toBe(false);
    component.toggleMenu();
    expect(component.menuAbierto()).toBe(true);
    component.cerrarMenu();
    expect(component.menuAbierto()).toBe(false);
  });

  it('cerrar sesión limpia el almacenamiento y navega a login', () => {
    const router = TestBed.inject(Router);
    const navigateSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    component.CerrarSesion();
    expect(sessionStorage.getItem(AUTH_SESSION_KEY)).toBeNull();
    expect(navigateSpy).toHaveBeenCalledWith(['/login']);
    authService.detenerMonitoreoInactividad();
  });
});
