import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Tipos } from '../modelo/tipos';

export interface ProductoP {
  id_tipo?: number;
  nombre?: string;
}

@Injectable({
  providedIn: 'root',
})
export class ServiceTipos {
  private apiUrlTipos = 'http://localhost:8080/Proyecto2No/tipos';

  constructor(private http: HttpClient) {}

  getTipos(): Observable<Tipos[]> {
    return this.http.get<Tipos[]>(this.apiUrlTipos);
  }


  createTipos(tipos: Tipos): Observable<Tipos> {
      return this.http.post<Tipos>(this.apiUrlTipos, tipos);
    }


  deleteTipos(tipos: Tipos) {
    return this.http.delete<Tipos>(this.apiUrlTipos + '/' + tipos.idTipo);
  }


    getTiposId(id: number) {
      return this.http.get<Tipos>(this.apiUrlTipos + '/' + id);
    }

  editTipos(tipos: Tipos) {
    return this.http.put<Tipos>(this.apiUrlTipos + '/' + tipos.idTipo,tipos);
  }
}
