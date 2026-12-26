import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Tipos } from '../../modelo/tipos';
import { ServiceTipos } from '../../Service/service-tipos';
import { Alert } from '../../Service/alert';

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
        console.log('Datos recibidos:', data);

        const id = data.idTipo;
        const nombre = data.nombreTipo;

        this.Tipos2.set({ idTipo: id, nombreTipo: nombre });
      },
      error: (err) => {
        console.error('Error al cargar:', err);
        this.alertService.error('No se pudo cargar el tipo');
        this.ListarTipos();
      },
    });
  }

  ActualizarTipos(): void {
    if (!this.Tipos2().nombreTipo) {
      this.alertService.warning('Complete todos los campos');
      return;
    }
    this.service.editTipos(this.Tipos2()).subscribe({
      next: () => {
        this.alertService.success('Se actualizó con éxito');
        this.ListarTipos();
      },
      error: (err) => {
        console.error('Error al actualizar:', err);
        this.alertService.error('No se pudo actualizar el tipo');
      },
    });
  }

  ListarTipos(): void {
    this.router.navigate(['/tipos/listar']);
  }
}
