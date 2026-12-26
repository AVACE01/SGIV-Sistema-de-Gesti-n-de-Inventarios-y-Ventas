import { Rol } from './rol';

export interface Usuario {
  id_usuario?: number;
  username: string;
  password?: string;
  nombre: string;
  correo?: string;
  telefono?: string;
  id_rol?: number;
  rol?: Rol;
  rol_nombre?: string;
  estado?: 'Activo' | 'Bloqueado';
  requiere_cambio_password?: boolean;
  /** JWT emitido por el backend en /auth/login. */
  token?: string;
}
