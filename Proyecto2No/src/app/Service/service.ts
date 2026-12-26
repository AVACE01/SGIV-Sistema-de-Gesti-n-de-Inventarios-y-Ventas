import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Producto } from '../modelo/productos';

export interface ProductoP {
  id_producto?: number;
  nombre?: string;
  cantidad?: number;
  id_tipo?: number;
}

@Injectable({
  providedIn: 'root',
})
export class Service {
  private readonly http = inject(HttpClient);
  private readonly Url = `${environment.apiBaseUrl}/productos`;

  getProducto(): Observable<Producto[]> {
    return this.http.get<Producto[]>(this.Url);
  }

  createProducto(producto: Producto): Observable<Producto> {
    return this.http.post<Producto>(this.Url, producto);
  }

  // este se usa para editar, trae el id
  getProductoId(id: number): Observable<Producto> {
    return this.http.get<Producto>(this.Url + '/' + id);
  }

  editProducto(producto: Producto): Observable<Producto> {
    return this.http.put<Producto>(this.Url + '/' + producto.idProducto, producto);
  }

  deleteProducto(producto: Producto): Observable<Producto> {
    return this.http.delete<Producto>(this.Url + '/' + producto.idProducto);
  }
}
