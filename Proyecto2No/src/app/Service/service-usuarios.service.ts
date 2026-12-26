import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Rol } from '../modelo/rol';
import { Usuario } from '../modelo/usuario';

@Injectable({
  providedIn: 'root',
})
export class ServiceUsuariosService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiBaseUrl}/usuarios`;

  // Listar usuarios
  getUsuarios(): Observable<Usuario[]> {
    return this.http.get<Usuario[]>(this.url);
  }

  // Listar roles (incluye sus permisos)
  getRoles(): Observable<Rol[]> {
    return this.http.get<Rol[]>(`${this.url}/roles`);
  }

  // Crear usuario
  createUsuario(usuario: Partial<Usuario>): Observable<Usuario> {
    return this.http.post<Usuario>(this.url, usuario);
  }

  // Bloquear / Activar usuario
  bloquearUsuario(id: number, nuevoEstado: 'Activo' | 'Bloqueado'): Observable<unknown> {
    return this.http.patch(`${this.url}/${id}/estado`, { estado: nuevoEstado });
  }

  // Resetear contraseña
  resetPassword(id: number, nuevaPassword: string): Observable<unknown> {
    return this.http.post(`${this.url}/${id}/reset-password`, { nuevaPassword });
  }

  // Eliminar usuario (opcional)
  deleteUsuario(id: number): Observable<unknown> {
    return this.http.delete(`${this.url}/${id}`);
  }
}
