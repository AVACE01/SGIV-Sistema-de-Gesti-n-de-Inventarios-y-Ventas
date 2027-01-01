import { Producto } from './productos';

export interface VentaDetalleItem {
  idProducto: number;
  nombre: string;
  precio: number;
  cantidad: number;
  stockDisponible: number;
  subtotal: number;
}

export interface VentaDetalleResponse {
  id?: number;
  producto?: Producto;
  nombreProducto?: string;
  precio: number;
  cantidad: number;
}

export interface Venta {
  id?: number;
  fechaRegistro?: string;
  total: number;
  detalles?: VentaDetalleResponse[];
}

export interface VentaRequest {
  usuarioId: number;
  detalles: {
    idProducto: number;
    cantidad: number;
    precio: number;
  }[];
}
