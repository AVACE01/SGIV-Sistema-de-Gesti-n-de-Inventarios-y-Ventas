import { HttpClient } from '@angular/common/http';
import { Injectable, NgZone, inject } from '@angular/core';
import { Router } from '@angular/router';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Usuario } from '../modelo/usuario';
import { Alert } from './alert';

/** Clave única de sesión en sessionStorage (token JWT + usuario). */
export const AUTH_SESSION_KEY = 'auth_session';

export function leerSesionGuardada(): Usuario | null {
  const raw = sessionStorage.getItem(AUTH_SESSION_KEY);
  if (!raw) {
    return null;
  }
  try {
    const sesion = JSON.parse(raw) as Usuario;
    return sesion && typeof sesion === 'object' ? sesion : null;
  } catch {
    return null;
  }
}

export function leerTokenGuardado(): string | null {
  return leerSesionGuardada()?.token ?? null;
}

export function limpiarSesionGuardada(): void {
  sessionStorage.removeItem(AUTH_SESSION_KEY);
}

@Injectable({
  providedIn: 'root',
})
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly ngZone = inject(NgZone);
  private readonly alertService = inject(Alert);

  private readonly url = `${environment.apiBaseUrl}/auth`;

  // Temporizador de inactividad: 2 minutos (120,000 ms)
  private readonly TIEMPO_INACTIVIDAD_MS = 2 * 60 * 1000;
  private timeoutId: ReturnType<typeof setTimeout> | null = null;
  private listenersRegistrados = false;
  private readonly eventosActividad = ['mousemove', 'mousedown', 'keydown', 'touchstart', 'scroll'];
  private readonly onActividad = () => this.reiniciarTemporizador();

  // Peticiones HTTP
  login(credenciales: { username: string; password: string }): Observable<Usuario> {
    return this.http.post<Usuario>(`${this.url}/login`, credenciales);
  }

  register(usuario: Usuario): Observable<Usuario> {
    return this.http.post<Usuario>(`${this.url}/register`, usuario);
  }

  // Flujo de recuperación en 2 pasos
  solicitarCodigo(contacto: string): Observable<{ mensaje: string }> {
    return this.http.post<{ mensaje: string }>(`${this.url}/solicitar-codigo`, { contacto });
  }

  validarCodigo(contacto: string, codigo: string): Observable<{ mensaje: string }> {
    return this.http.post<{ mensaje: string }>(`${this.url}/validar-codigo`, { contacto, codigo });
  }

  restablecerPassword(
    contacto: string,
    codigo: string,
    nuevaPassword: string,
  ): Observable<{ mensaje: string }> {
    return this.http.post<{ mensaje: string }>(`${this.url}/restablecer-password`, {
      contacto,
      codigo,
      nuevaPassword,
    });
  }

  cambiarPassword(contacto: string, nuevaPassword: string): Observable<{ mensaje: string }> {
    return this.http.post<{ mensaje: string }>(`${this.url}/recuperar-password`, {
      contacto,
      nuevaPassword,
    });
  }

  // Manejo de sesión: token + usuario en una sola clave de sessionStorage.
  guardarSesion(usuario: Usuario): void {
    const sesion: Usuario = { ...usuario };
    delete sesion.password;
    sessionStorage.setItem(AUTH_SESSION_KEY, JSON.stringify(sesion));
    this.iniciarMonitoreoInactividad();
  }

  obtenerToken(): string | null {
    return leerTokenGuardado();
  }

  obtenerSesion(): Usuario | null {
    return leerSesionGuardada();
  }

  isAutenticado(): boolean {
    return this.obtenerToken() !== null && this.obtenerSesion() !== null;
  }

  // Validación estricta: Solo rol 1 es Administrador, cualquier rol mayor a 1 es false
  esAdmin(): boolean {
    const usuario = this.obtenerSesion();
    const idRol = usuario?.id_rol ?? usuario?.rol?.id_rol ?? usuario?.rol?.idRol;
    return usuario?.rol?.nombre === 'Administrador' || idRol === 1;
  }

  obtenerIdRol(): number {
    const usuario = this.obtenerSesion();
    const idRol = usuario?.id_rol ?? usuario?.rol?.id_rol ?? usuario?.rol?.idRol;
    return idRol ? Number(idRol) : 3;
  }

  puedeVerProductos(): boolean {
    const idRol = this.obtenerIdRol();
    return idRol === 1 || idRol === 2;
  }

  puedeVerTipos(): boolean {
    const idRol = this.obtenerIdRol();
    return idRol === 1 || idRol === 2;
  }

  puedeVerVentas(): boolean {
    const idRol = this.obtenerIdRol();
    return idRol === 1 || idRol === 2 || idRol === 3;
  }

  cerrarSesion(mensajeAlerta?: string): void {
    this.detenerMonitoreoInactividad();
    limpiarSesionGuardada();

    if (mensajeAlerta) {
      this.alertService.warning(mensajeAlerta);
    }

    this.router.navigate(['/login']);
  }

  // Monitoreo de Inactividad (2 Minutos)
  iniciarMonitoreoInactividad(): void {
    this.reiniciarTemporizador();

    if (!this.listenersRegistrados) {
      // Ejecutamos fuera de Angular para evitar ciclos innecesarios de Change Detection
      this.ngZone.runOutsideAngular(() => {
        this.eventosActividad.forEach((evento) => {
          window.addEventListener(evento, this.onActividad, { passive: true });
        });
      });

      this.listenersRegistrados = true;
    }
  }

  private reiniciarTemporizador(): void {
    if (this.timeoutId) {
      clearTimeout(this.timeoutId);
      this.timeoutId = null;
    }

    if (!this.isAutenticado()) {
      return;
    }

    this.timeoutId = setTimeout(() => {
      this.cerrarSesion('Tu sesión ha expirado por inactividad.');
    }, this.TIEMPO_INACTIVIDAD_MS);
  }

  detenerMonitoreoInactividad(): void {
    if (this.timeoutId) {
      clearTimeout(this.timeoutId);
      this.timeoutId = null;
    }
    if (this.listenersRegistrados) {
      this.ngZone.runOutsideAngular(() => {
        this.eventosActividad.forEach((evento) => {
          window.removeEventListener(evento, this.onActividad);
        });
      });
      this.listenersRegistrados = false;
    }
  }
}
