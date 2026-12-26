import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Venta, VentaRequest } from '../modelo/venta';

@Injectable({
  providedIn: 'root',
})
export class ServiceVentasService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiBaseUrl}/ventas`;

  getVentas(): Observable<Venta[]> {
    return this.http.get<Venta[]>(this.url);
  }

  getVentaId(id: number): Observable<Venta> {
    return this.http.get<Venta>(`${this.url}/${id}`);
  }

  registrarVenta(venta: VentaRequest): Observable<Venta> {
    return this.http.post<Venta>(this.url, venta);
  }

  eliminarVenta(id: number): Observable<unknown> {
    return this.http.delete(`${this.url}/${id}`);
  }
}
