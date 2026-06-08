import { Injectable } from '@angular/core';
import { Producto } from '../modelo/productos';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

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
  private Url = 'http://localhost:8080/Proyecto2No/productos';

  constructor(private http: HttpClient) {}

  getProducto(): Observable<Producto[]> {
    return this.http.get<Producto[]>(this.Url);
  }

  createProducto(producto: Producto): Observable<Producto> {
    return this.http.post<Producto>(this.Url, producto);
  }

  //este se usa para editar, trae el id
  getProductoId(id: number) {
    return this.http.get<Producto>(this.Url + '/' + id);
  }

  editProducto(producto: Producto) {
    return this.http.put<Producto>(this.Url + '/' + producto.idProducto,producto);
  }

  deleteProducto(producto: Producto) {
    return this.http.delete<Producto>(this.Url + '/' + producto.idProducto);
  }
}
