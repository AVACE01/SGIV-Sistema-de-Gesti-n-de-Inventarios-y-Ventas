import { NgClass } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Rol } from '../../modelo/rol';
import { Usuario } from '../../modelo/usuario';
import { mensajeDeError } from '../../interceptors/error.interceptor';
import { ServiceUsuariosService } from '../../Service/service-usuarios.service';
import { Alert } from '../../Service/alert';

interface NuevoUsuario {
  username: string;
  password: string;
  nombre: string;
  correo: string;
  telefono: string;
  id_rol: number;
  estado: 'Activo' | 'Bloqueado';
}

const NUEVO_USUARIO_INICIAL: NuevoUsuario = {
  username: '',
  password: '',
  nombre: '',
  correo: '',
  telefono: '',
  id_rol: 3,
  estado: 'Activo',
};

@Component({
  selector: 'app-gestion-usuarios',
  standalone: true,
  imports: [NgClass, FormsModule],
  templateUrl: './gestion-usuarios.component.html',
  styleUrls: ['./gestion-usuarios.component.css'],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GestionUsuariosComponent implements OnInit {
  private readonly usuarioService = inject(ServiceUsuariosService);
  private readonly alertService = inject(Alert);

  readonly usuarios = signal<Usuario[]>([]);
  readonly roles = signal<Rol[]>([]);
  readonly cargando = signal(false);
  readonly errorCarga = signal('');
  readonly guardando = signal(false);
  readonly filtroTexto = signal('');

  // Modal / Formulario de Creación
  readonly mostrarFormularioCrear = signal(false);
  readonly nuevoUsuario = signal<NuevoUsuario>({ ...NUEVO_USUARIO_INICIAL });

  readonly usuariosFiltrados = computed(() => {
    const usuarios = this.usuarios();
    const texto = this.filtroTexto();
    if (!texto || texto.trim() === '') {
      return usuarios;
    }
    const txt = texto.toLowerCase().trim();
    return usuarios.filter(
      (u) =>
        (u.username && u.username.toLowerCase().includes(txt)) ||
        (u.nombre && u.nombre.toLowerCase().includes(txt)) ||
        (u.correo && u.correo.toLowerCase().includes(txt)) ||
        (u.rol?.nombre && u.rol.nombre.toLowerCase().includes(txt)) ||
        (u.estado && u.estado.toLowerCase().includes(txt)),
    );
  });

  // 2. CARGAR LA TABLA AL ENTRAR AL COMPONENTE
  ngOnInit(): void {
    this.cargarUsuarios();
    this.cargarRoles();
  }

  cargarUsuarios(): void {
    this.cargando.set(true);
    this.errorCarga.set('');
    this.usuarioService.getUsuarios().subscribe({
      next: (data) => {
        this.usuarios.set(data);
        this.cargando.set(false);
      },
      error: (err) => {
        this.usuarios.set([]);
        this.errorCarga.set(mensajeDeError(err, 'No se pudieron cargar los usuarios del servidor'));
        this.cargando.set(false);
      },
    });
  }

  cargarRoles(): void {
    this.usuarioService.getRoles().subscribe({
      next: (data) => {
        // ADR-0014: un administrador de tenant no puede crear otro Administrador (id_rol = 1).
        this.roles.set(data.filter((r) => Number(r.id_rol ?? r.idRol) !== 1));
      },
      error: () => {
        // Roles de respaldo (sin Administrador)
        this.roles.set([
          { id_rol: 2, idRol: 2, nombre: 'Supervisor' },
          { id_rol: 3, idRol: 3, nombre: 'Empleado' },
        ]);
      },
    });
  }

  actualizarCampo<K extends keyof NuevoUsuario>(campo: K, valor: NuevoUsuario[K]): void {
    this.nuevoUsuario.update((u) => ({ ...u, [campo]: valor }));
  }

  toggleFormularioCrear(): void {
    this.mostrarFormularioCrear.update((mostrar) => !mostrar);
  }

  // 1. GUARDAR USUARIO (Validación limpia y alertas amigables)
  guardarUsuario(): void {
    if (this.guardando()) {
      return;
    }
    const nuevo = this.nuevoUsuario();
    // Solo validamos estrictamente username, password, correo y rol
    if (!nuevo.username || !nuevo.password || !nuevo.correo || !nuevo.id_rol) {
      this.mostrarAlerta(
        'Por favor completa los campos obligatorios (*): Usuario, Contraseña, Correo y Rol',
        'warning',
      );
      return;
    }

    const payload: Partial<Usuario> = {
      username: nuevo.username.trim(),
      password: nuevo.password.trim(),
      nombre: nuevo.nombre ? nuevo.nombre.trim() : nuevo.username.trim(),
      correo: nuevo.correo.trim(),
      telefono:
        nuevo.telefono && nuevo.telefono.trim().length > 0 ? nuevo.telefono.trim() : undefined,
      id_rol: Number(nuevo.id_rol),
      estado: 'Activo',
    };

    this.guardando.set(true);
    this.usuarioService.createUsuario(payload).subscribe({
      next: () => {
        this.guardando.set(false);
        this.mostrarAlerta('Usuario registrado exitosamente', 'success');
        this.mostrarFormularioCrear.set(false);
        this.limpiarFormulario();
        this.cargarUsuarios(); // Recarga la tabla
      },
      error: (err) => {
        this.guardando.set(false);
        const mensajeBackend: string = err.error?.mensaje || '';

        // Interceptamos y filtramos errores específicos de duplicidad
        if (
          mensajeBackend.toLowerCase().includes('correo') ||
          (mensajeBackend.toLowerCase().includes('duplicate entry') &&
            mensajeBackend.toLowerCase().includes('correo'))
        ) {
          this.mostrarAlerta(
            'El correo ya está registrado en el sistema. Ingrese uno diferente.',
            'danger',
          );
        } else if (
          mensajeBackend.toLowerCase().includes('nombre de usuario') ||
          mensajeBackend.toLowerCase().includes('username') ||
          mensajeBackend.toLowerCase().includes('duplicate entry')
        ) {
          this.mostrarAlerta('El nombre de usuario ya está en uso. Elija otro nombre.', 'danger');
        } else {
          this.mostrarAlerta(
            mensajeDeError(err, 'Error al crear usuario en el servidor.'),
            'danger',
          );
        }
      },
    });
  }

  // 3. CAMBIAR ESTADO (BLOQUEAR / ACTIVAR)
  cambiarEstado(usuario: Usuario): void {
    const id = usuario.id_usuario;
    if (!id) return;

    const nuevoEstado: 'Activo' | 'Bloqueado' =
      usuario.estado === 'Activo' ? 'Bloqueado' : 'Activo';

    this.usuarioService.bloquearUsuario(id, nuevoEstado).subscribe({
      next: () => {
        this.usuarios.update((lista) =>
          lista.map((u) => (u.id_usuario === id ? { ...u, estado: nuevoEstado } : u)),
        );
        this.mostrarAlerta(
          `El usuario "${usuario.username}" ahora está: ${nuevoEstado}`,
          'success',
        );
      },
      error: (err) => {
        this.mostrarAlerta(
          mensajeDeError(err, 'No se pudo cambiar el estado del usuario'),
          'danger',
        );
      },
    });
  }

  // 5. BOTÓN RESET CLAVE (solicita nueva clave con la política vigente)
  resetearPassword(usuario: Usuario): void {
    const id = usuario.id_usuario;
    if (!id) return;

    const nuevaClave = window.prompt(
      `Ingresa la nueva contraseña para el usuario "${usuario.username}" (mínimo 8 caracteres, con mayúscula, minúscula y número):`,
      '',
    );

    if (nuevaClave === null) {
      // El usuario hizo clic en Cancelar
      return;
    }

    if (nuevaClave.trim() === '') {
      this.mostrarAlerta('La contraseña no puede estar vacía', 'warning');
      return;
    }

    this.usuarioService.resetPassword(id, nuevaClave.trim()).subscribe({
      next: () => {
        this.mostrarAlerta(`Contraseña actualizada con éxito para "${usuario.username}"`, 'info');
      },
      error: (err) => {
        this.mostrarAlerta(mensajeDeError(err, 'No se pudo actualizar la contraseña'), 'danger');
      },
    });
  }

  limpiarFormulario(): void {
    this.nuevoUsuario.set({ ...NUEVO_USUARIO_INICIAL });
  }

  mostrarAlerta(texto: string, tipo: 'success' | 'danger' | 'warning' | 'info'): void {
    if (tipo === 'success') {
      this.alertService.success(texto);
    } else if (tipo === 'danger') {
      this.alertService.error(texto);
    } else if (tipo === 'warning') {
      this.alertService.warning(texto);
    } else {
      this.alertService.info(texto);
    }
  }
}
