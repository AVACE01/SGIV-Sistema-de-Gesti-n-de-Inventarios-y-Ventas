import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { Alert } from '../../Service/alert';

@Component({
  selector: 'app-alert-host',
  templateUrl: './alert-host.component.html',
  styleUrl: './alert-host.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AlertHostComponent {
  private readonly alertService = inject(Alert);
  readonly alertas = this.alertService.alertas;

  cerrar(id: number): void {
    this.alertService.cerrar(id);
  }
}
