import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Tipos } from '../../modelo/tipos';
import { ServiceTipos } from '../../Service/service-tipos';
import { Alert } from '../../Service/alert';
import { mensajeDeError } from '../../interceptors/error.interceptor';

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
  readonly guardando = signal(false);

  actualizarNombreTipo(valor: string): void {
    this.Tipos.update((t) => ({ ...t, nombreTipo: valor }));
  }

  GuardarTipos(): void {
    if (this.guardando()) {
      return;
    }
    if (!this.Tipos().nombreTipo || !this.Tipos().nombreTipo.trim()) {
      this.alertService.warning('Complete todos los campos');
      return;
    }
    this.guardando.set(true);
    this.service.createTipos(this.Tipos()).subscribe({
      next: () => {
        this.guardando.set(false);
        this.alertService.success('Se agregó con éxito');
        this.ListarTipos();
      },
      error: (err) => {
        this.guardando.set(false);
        this.alertService.error(mensajeDeError(err, 'No se pudo guardar el tipo'));
      },
    });
  }

  ListarTipos(): void {
    this.router.navigate(['/tipos/listar']);
  }
}
