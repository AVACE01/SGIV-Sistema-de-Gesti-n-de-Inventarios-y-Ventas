import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Tipos } from '../../modelo/tipos';
import { ServiceTipos } from '../../Service/service-tipos';
import { Alert } from '../../Service/alert';

@Component({
  selector: 'app-add',
  imports: [FormsModule],
  templateUrl: './add.html',
  styleUrl: './add.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AddTipos {
  private readonly service = inject(ServiceTipos);
  private readonly router = inject(Router);
  private readonly alertService = inject(Alert);

  readonly Tipos = signal<Tipos>(new Tipos());

  actualizarNombreTipo(valor: string): void {
    this.Tipos.update((t) => ({ ...t, nombreTipo: valor }));
  }

  GuardarTipos(): void {
    if (!this.Tipos().nombreTipo) {
      this.alertService.warning('Complete todos los campos');
      return;
    }
    this.service.createTipos(this.Tipos()).subscribe({
      next: () => {
        this.alertService.success('Se agregó con éxito');
        this.ListarTipos();
      },
      error: (err) => {
        console.error('Error al guardar:', err);
        this.alertService.error('No se pudo guardar el tipo');
      },
    });
  }

  ListarTipos(): void {
    this.router.navigate(['/tipos/listar']);
  }
}
