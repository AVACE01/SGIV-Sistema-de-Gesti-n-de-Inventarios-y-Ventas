import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Tipos } from '../../modelo/tipos';
import { ServiceTipos } from '../../Service/service-tipos';
import { ConfirmModalComponent } from '../../shared/confirm-modal/confirm-modal.component';
import { Alert } from '../../Service/alert';

@Component({
  selector: 'app-listar',
  standalone: true,
  imports: [FormsModule, ConfirmModalComponent],
  templateUrl: './listar.html',
  styleUrl: './listar.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Listartipos implements OnInit {
  private readonly service = inject(ServiceTipos);
  private readonly router = inject(Router);
  private readonly alertService = inject(Alert);

  readonly Tipos2 = signal<Tipos[]>([]);
  readonly filtroTexto = signal('');
  readonly cargando = signal(false);
  readonly errorCarga = signal('');

  readonly mostrarModalEliminar = signal(false);
  readonly tipoAEliminar = signal<Tipos | null>(null);

  readonly tiposFiltrados = computed(() => {
    const tipos = this.Tipos2();
    const texto = this.filtroTexto();
    if (!texto || texto.trim() === '') {
      return tipos;
    }
    const txt = texto.toLowerCase().trim();
    return tipos.filter((t) => t.nombreTipo && t.nombreTipo.toLowerCase().includes(txt));
  });

  ngOnInit(): void {
    this.ListarTipos();
  }

  ListarTipos(): void {
    this.cargando.set(true);
    this.errorCarga.set('');
    this.service.getTipos().subscribe({
      next: (data) => {
        this.Tipos2.set(data);
        this.cargando.set(false);
      },
      error: (err) => {
        this.Tipos2.set([]);
        this.errorCarga.set(
          err?.mensajeUsuario || 'No se pudieron cargar los tipos de producto. Intenta nuevamente.',
        );
        this.cargando.set(false);
      },
    });
  }

  NuevoTipos(): void {
    this.router.navigate(['tipos/add']);
  }

  DeteleTipos(tipos: Tipos): void {
    this.tipoAEliminar.set(tipos);
    this.mostrarModalEliminar.set(true);
  }

  confirmarEliminacion(): void {
    const tipo = this.tipoAEliminar();
    if (!tipo) return;

    this.service.deleteTipos(tipo).subscribe({
      next: () => {
        const nombre = tipo.nombreTipo;
        this.mostrarModalEliminar.set(false);
        this.tipoAEliminar.set(null);
        this.alertService.success(`Tipo de producto "${nombre}" eliminado con éxito.`);
        this.ListarTipos();
      },
      error: (err) => {
        this.mostrarModalEliminar.set(false);
        this.tipoAEliminar.set(null);
        this.alertService.error(
          err?.mensajeUsuario || 'No se pudo eliminar el tipo de producto. Intenta nuevamente.',
        );
      },
    });
  }

  cancelarEliminacion(): void {
    this.mostrarModalEliminar.set(false);
    this.tipoAEliminar.set(null);
  }

  EditarTipos(tipos: Tipos): void {
    localStorage.setItem('idTipo', tipos.idTipo.toString());
    this.router.navigate(['tipos/edit']);
  }
}
