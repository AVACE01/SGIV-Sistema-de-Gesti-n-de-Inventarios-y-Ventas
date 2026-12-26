import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { Router, RouterLink, RouterOutlet } from '@angular/router';
import { Usuario } from '../../modelo/usuario';
import { AuthService } from '../../Service/auth.service';

@Component({
  selector: 'app-admin-layout',
  standalone: true,
  imports: [RouterOutlet, RouterLink],
  templateUrl: './admin-layout.component.html',
  styleUrl: './admin-layout.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminLayoutComponent implements OnInit {
  private readonly router = inject(Router);
  private readonly authService = inject(AuthService);

  readonly menuAbierto = signal(false);
  readonly sesion = signal<Usuario | null>(this.authService.obtenerSesion());
  readonly autenticado = computed(() => this.sesion() !== null);

  private readonly idRol = computed(() => {
    const usuario = this.sesion();
    const id = usuario?.id_rol ?? usuario?.rol?.id_rol ?? usuario?.rol?.idRol;
    return id ? Number(id) : 3;
  });

  readonly esAdmin = computed(() => {
    const usuario = this.sesion();
    return usuario?.rol?.nombre === 'Administrador' || this.idRol() === 1;
  });

  readonly puedeVerProductos = computed(() => {
    const idRol = this.idRol();
    return idRol === 1 || idRol === 2;
  });

  readonly puedeVerTipos = computed(() => {
    const idRol = this.idRol();
    return idRol === 1 || idRol === 2;
  });

  readonly puedeVerVentas = computed(() => {
    const idRol = this.idRol();
    return idRol === 1 || idRol === 2 || idRol === 3;
  });

  ngOnInit(): void {
    if (this.authService.isAutenticado()) {
      this.authService.iniciarMonitoreoInactividad();
    }
  }

  toggleMenu(): void {
    this.menuAbierto.update((abierto) => !abierto);
  }

  cerrarMenu(): void {
    this.menuAbierto.set(false);
  }

  Listar(): void {
    this.router.navigate(['/listar']);
  }

  ListarTipos(): void {
    this.router.navigate(['/tipos/listar']);
  }

  irAVentas(): void {
    this.router.navigate(['/ventas']);
  }

  ListarUsuarios(): void {
    this.router.navigate(['/admin/gestion-usuarios']);
  }

  irAPermisos(): void {
    this.router.navigate(['/admin/permisos']);
  }

  CerrarSesion(): void {
    this.authService.cerrarSesion();
  }
}
