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

  readonly Tipos2 = signal<Tipos[]>([]);
  readonly filtroTexto = signal('');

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
    this.service.getTipos().subscribe((data) => {
      this.Tipos2.set(data);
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
        this.mostrarModalEliminar.set(false);
        this.tipoAEliminar.set(null);
        this.ListarTipos();
      },
      error: (err) => {
        console.error('Error al eliminar:', err);
        this.mostrarModalEliminar.set(false);
        this.tipoAEliminar.set(null);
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
