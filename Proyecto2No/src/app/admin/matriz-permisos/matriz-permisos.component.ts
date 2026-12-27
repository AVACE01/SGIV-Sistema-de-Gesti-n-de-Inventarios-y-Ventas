import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { Rol } from '../../modelo/rol';
import { ServiceUsuariosService } from '../../Service/service-usuarios.service';
import { Alert } from '../../Service/alert';

export interface CatalogoPermiso {
  clave: string;
  nombre: string;
  descripcion: string;
}

@Component({
  selector: 'app-matriz-permisos',
  standalone: true,
  imports: [],
  templateUrl: './matriz-permisos.component.html',
  styleUrls: ['./matriz-permisos.component.css'],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatrizPermisosComponent implements OnInit {
  private readonly usuariosService = inject(ServiceUsuariosService);
  private readonly alertService = inject(Alert);

  readonly roles = signal<Rol[]>([]);
  readonly cargando = signal(false);
  readonly errorCarga = signal('');

  // Catálogo de permisos mostrado en la matriz; el estado real de cada celda
  // se resuelve con los permisos que devuelve el backend por rol.
  readonly catalogoPermisos: readonly CatalogoPermiso[] = [
    {
      clave: 'ventas:ver',
      nombre: 'Ver Ventas',
      descripcion: 'Acceso y visualización del módulo de ventas',
    },
    {
      clave: 'productos:ver',
      nombre: 'Ver Productos',
      descripcion: 'Acceso y visualización del catálogo de productos',
    },
    {
      clave: 'productos:crear',
      nombre: 'Crear Productos',
      descripcion: 'Registrar nuevos productos en el catálogo',
    },
    {
      clave: 'productos:editar',
      nombre: 'Editar Productos',
      descripcion: 'Modificar datos de productos existentes',
    },
    {
      clave: 'productos:eliminar',
      nombre: 'Eliminar Productos',
      descripcion: 'Eliminar productos del sistema',
    },
    {
      clave: 'tipos:ver',
      nombre: 'Ver Tipos',
      descripcion: 'Acceso y visualización de categorías de productos',
    },
    {
      clave: 'tipos:crear',
      nombre: 'Crear Tipos',
      descripcion: 'Registrar nuevas categorías de productos',
    },
    {
      clave: 'tipos:editar',
      nombre: 'Editar Tipos',
      descripcion: 'Modificar categorías existentes',
    },
    {
      clave: 'tipos:eliminar',
      nombre: 'Eliminar Tipos',
      descripcion: 'Eliminar categorías del catálogo',
    },
    {
      clave: 'usuarios:gestionar',
      nombre: 'Gestión de Usuarios',
      descripcion: 'Crear usuarios, bloquear/activar y resetear claves',
    },
  ];

  ngOnInit(): void {
    this.cargarRolesYPermisos();
  }

  cargarRolesYPermisos(): void {
    this.cargando.set(true);
    this.errorCarga.set('');
    this.usuariosService.getRoles().subscribe({
      next: (roles) => {
        this.roles.set(roles);
        this.cargando.set(false);
      },
      error: () => {
        this.roles.set([]);
        const mensaje = 'No se pudieron cargar los roles y permisos desde el servidor.';
        this.errorCarga.set(mensaje);
        this.alertService.error(mensaje);
        this.cargando.set(false);
      },
    });
  }

  // Verifica con los datos reales del backend si el rol tiene asignado el permiso.
  tienePermiso(rolId: number, clavePermiso: string): boolean {
    const rol = this.roles().find((r) => (r.idRol ?? r.id_rol) === rolId);
    return rol?.permisos?.some((permiso) => permiso.nombreClave === clavePermiso) ?? false;
  }
}
