import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Tipos } from '../../modelo/tipos';
import { ServiceTipos } from '../../Service/service-tipos';
import { Alert } from '../../Service/alert';
import { mensajeDeError } from '../../interceptors/error.interceptor';

@Component({
  selector: 'app-edit',
  imports: [FormsModule],
  templateUrl: './edit.html',
  styleUrl: './edit.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EditTipos implements OnInit {
  private readonly service = inject(ServiceTipos);
  private readonly router = inject(Router);
  private readonly alertService = inject(Alert);

  readonly Tipos2 = signal<Tipos>(new Tipos());
  readonly guardando = signal(false);

  ngOnInit(): void {
    this.EditarTipos();
  }

  actualizarNombreTipo(valor: string): void {
    this.Tipos2.update((t) => ({ ...t, nombreTipo: valor }));
  }

  EditarTipos(): void {
    const idTipow = localStorage.getItem('idTipo');
    if (!idTipow) {
      this.alertService.warning('No se encontró el tipo a editar');
      this.ListarTipos();
      return;
    }
    const idTipo = +idTipow;
    if (isNaN(idTipo)) {
      this.alertService.warning('ID inválido');
      this.ListarTipos();
      return;
    }

    this.service.getTiposId(idTipo).subscribe({
      next: (data) => {
        this.Tipos2.set({ idTipo: data.idTipo, nombreTipo: data.nombreTipo });
      },
      error: (err) => {
        this.alertService.error(mensajeDeError(err, 'No se pudo cargar el tipo'));
        this.ListarTipos();
      },
    });
  }

  ActualizarTipos(): void {
    if (this.guardando()) {
      return;
    }
    if (!this.Tipos2().nombreTipo || !this.Tipos2().nombreTipo.trim()) {
      this.alertService.warning('Complete todos los campos');
      return;
    }
    this.guardando.set(true);
    this.service.editTipos(this.Tipos2()).subscribe({
      next: () => {
        this.guardando.set(false);
        this.alertService.success('Se actualizó con éxito');
        this.ListarTipos();
      },
      error: (err) => {
        this.guardando.set(false);
        this.alertService.error(mensajeDeError(err, 'No se pudo actualizar el tipo'));
      },
    });
  }

  ListarTipos(): void {
    this.router.navigate(['/tipos/listar']);
  }
}
