import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  HostListener,
  effect,
  input,
  output,
  viewChild,
} from '@angular/core';

@Component({
  selector: 'app-confirm-modal',
  standalone: true,
  template: `
    @if (mostrar()) {
      <div class="modal-backdrop-custom d-flex align-items-center justify-content-center">
        <div
          #dialogo
          class="modal-dialog-custom bg-white rounded-4 shadow-lg overflow-hidden animate-fade-in"
          role="dialog"
          aria-modal="true"
          aria-labelledby="confirm-modal-titulo"
          aria-describedby="confirm-modal-mensaje"
          tabindex="-1"
        >
          <!-- Encabezado con icono de advertencia -->
          <div class="p-4 text-center border-bottom bg-light">
            <div class="mb-2 text-warning display-5" aria-hidden="true">
              <i class="bi bi-exclamation-triangle-fill"></i>
            </div>
            <h5 id="confirm-modal-titulo" class="fw-bold mb-1 text-dark">{{ titulo() }}</h5>
            <p id="confirm-modal-mensaje" class="text-muted small mb-0">{{ mensaje() }}</p>
          </div>

          <!-- Botones de Acción (Aceptar / Cancelar) -->
          <div class="p-3 d-flex justify-content-end gap-2 bg-light border-top">
            <button
              type="button"
              class="btn btn-outline-secondary px-4 fw-semibold rounded-3"
              (click)="onCancelar()"
            >
              Cancelar
            </button>
            <button
              type="button"
              class="btn btn-danger px-4 fw-semibold rounded-3 shadow-sm"
              (click)="onAceptar()"
            >
              Aceptar
            </button>
          </div>
        </div>
      </div>
    }
  `,
  styles: [
    `
      .modal-backdrop-custom {
        position: fixed;
        top: 0;
        left: 0;
        width: 100vw;
        height: 100vh;
        background-color: rgba(0, 0, 0, 0.55);
        backdrop-filter: blur(2px);
        z-index: 1055;
      }
      .modal-dialog-custom {
        width: 90%;
        max-width: 440px;
      }
      .animate-fade-in {
        animation: fadeIn 0.2s ease-out;
      }
      @keyframes fadeIn {
        from {
          opacity: 0;
          transform: scale(0.95);
        }
        to {
          opacity: 1;
          transform: scale(1);
        }
      }
    `,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ConfirmModalComponent {
  readonly mostrar = input(false);
  readonly titulo = input('Confirmar acción');
  readonly mensaje = input('¿Estás seguro de que deseas realizar esta acción?');

  readonly confirmar = output<void>();
  readonly cancelar = output<void>();

  private readonly dialogo = viewChild<ElementRef<HTMLElement>>('dialogo');

  constructor() {
    // Al abrir el diálogo se mueve el foco dentro del modal para que los
    // lectores de pantalla y el teclado operen sobre él.
    effect(() => {
      if (this.mostrar()) {
        setTimeout(() => {
          const boton = this.dialogo()?.nativeElement.querySelector<HTMLElement>('button');
          boton?.focus();
        });
      }
    });
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    if (this.mostrar()) {
      this.onCancelar();
    }
  }

  onAceptar(): void {
    this.confirmar.emit();
  }

  onCancelar(): void {
    this.cancelar.emit();
  }
}
