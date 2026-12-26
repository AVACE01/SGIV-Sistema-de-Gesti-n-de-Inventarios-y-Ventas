import { Permiso } from './permiso';

export interface Rol {
  id_rol?: number;
  idRol?: number;
  nombre: string;
  permisos?: Permiso[];
}
