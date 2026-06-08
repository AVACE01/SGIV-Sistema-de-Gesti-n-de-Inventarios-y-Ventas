import { Tipos } from "./tipos";

export class Producto {
  idProducto!: number;
  nombre!: string;
  cantidad!: number;
  idTipo: Tipos | null = null;
}


