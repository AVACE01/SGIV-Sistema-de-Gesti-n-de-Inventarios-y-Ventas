import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Tipos } from '../modelo/tipos';

export interface ProductoP {
  id_tipo?: number;
  nombre?: string;
}

@Injectable({
  providedIn: 'root',
})
export class ServiceTipos {
  private readonly http = inject(HttpClient);
  private readonly apiUrlTipos = `${environment.apiBaseUrl}/tipos`;

  getTipos(): Observable<Tipos[]> {
    return this.http.get<Tipos[]>(this.apiUrlTipos);
  }

  createTipos(tipos: Tipos): Observable<Tipos> {
    return this.http.post<Tipos>(this.apiUrlTipos, tipos);
  }

  deleteTipos(tipos: Tipos): Observable<Tipos> {
    return this.http.delete<Tipos>(this.apiUrlTipos + '/' + tipos.idTipo);
  }

  getTiposId(id: number): Observable<Tipos> {
    return this.http.get<Tipos>(this.apiUrlTipos + '/' + id);
  }

  editTipos(tipos: Tipos): Observable<Tipos> {
    return this.http.put<Tipos>(this.apiUrlTipos + '/' + tipos.idTipo, tipos);
  }
}
