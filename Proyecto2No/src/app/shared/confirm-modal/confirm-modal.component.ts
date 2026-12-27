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
          class="modal-dialog-custom modal-card-danger"
          role="dialog"
          aria-modal="true"
          aria-labelledby="confirm-modal-titulo"
          aria-describedby="confirm-modal-mensaje"
          tabindex="-1"
        >
          <div class="modal-card__body">
            <span class="modal-card__icon" aria-hidden="true">
              <i class="bi bi-exclamation-triangle-fill"></i>
            </span>
            <div class="modal-card__content">
              <h5 id="confirm-modal-titulo" class="modal-card__title">{{ titulo() }}</h5>
              <p id="confirm-modal-mensaje" class="modal-card__message">{{ mensaje() }}</p>
            </div>
            <button
              type="button"
              class="modal-card__close"
              (click)="onCancelar()"
              aria-label="Cerrar confirmación"
            >
              <i class="bi bi-x-lg" aria-hidden="true"></i>
            </button>
          </div>

          <div class="modal-card__actions">
            <button
              type="button"
              class="btn btn-outline-secondary px-4 fw-semibold rounded-3"
              (click)="onCancelar()"
            >
              {{ textoCancelar() }}
            </button>
            <button
              type="button"
              class="btn btn-danger px-4 fw-semibold rounded-3 shadow-sm"
              (click)="onAceptar()"
            >
              <i class="bi bi-trash me-1" aria-hidden="true"></i>
              {{ textoConfirmar() }}
            </button>
          </div>

          <span class="modal-card__accent" aria-hidden="true"></span>
        </div>
      </div>
    }
  `,
  styles: [
    `
      .modal-backdrop-custom {
        position: fixed;
        inset: 0;
        background-color: rgba(0, 0, 0, 0.55);
        backdrop-filter: blur(2px);
        z-index: 1055;
      }
      .modal-dialog-custom {
        position: relative;
        width: min(26rem, calc(100% - 2rem));
        overflow: hidden;
        background-color: var(--p2n-surface, #fff);
        border: 1px solid var(--p2n-border, #e5e7eb);
        border-left: 0.35rem solid var(--alerta-color, var(--bs-danger, #dc3545));
        border-radius: 0.9rem;
        box-shadow: var(--p2n-shadow-hover, 0 1rem 2.5rem rgba(0, 0, 0, 0.18));
        animation: fadeIn 0.2s ease-out;
      }
      .modal-card__body {
        display: flex;
        align-items: flex-start;
        gap: 0.875rem;
        padding: 1.15rem 1rem 1rem;
      }
      .modal-card__icon {
        display: inline-flex;
        flex: 0 0 auto;
        align-items: center;
        justify-content: center;
        width: 2.5rem;
        height: 2.5rem;
        border-radius: 50%;
        background-color: color-mix(in srgb, var(--alerta-color, #dc3545) 15%, transparent);
        color: var(--alerta-color, #dc3545);
        font-size: 1.2rem;
      }
      .modal-card__content {
        flex: 1 1 auto;
        min-width: 0;
      }
      .modal-card__title {
        margin: 0;
        font-size: 0.95rem;
        font-weight: 600;
        color: var(--p2n-text, #111827);
      }
      .modal-card__message {
        margin: 0.15rem 0 0;
        font-size: 0.85rem;
        line-height: 1.45;
        color: var(--p2n-muted, #6b7280);
        overflow-wrap: anywhere;
      }
      .modal-card__close {
        display: inline-flex;
        flex: 0 0 auto;
        align-items: center;
        justify-content: center;
        width: 1.85rem;
        height: 1.85rem;
        padding: 0;
        border: 0;
        border-radius: 0.55rem;
        background: transparent;
        color: var(--p2n-muted, #6b7280);
        font-size: 0.85rem;
      }
      .modal-card__close:hover {
        background-color: var(--p2n-bg, #f3f4f6);
        color: var(--p2n-text, #111827);
      }
      .modal-card__close:focus-visible {
        outline: 2px solid var(--alerta-color, #dc3545);
        outline-offset: 2px;
      }
      .modal-card__actions {
        display: flex;
        justify-content: flex-end;
        gap: 0.5rem;
        padding: 0 1rem 1rem;
      }
      .modal-card__accent {
        position: absolute;
        bottom: 0;
        left: 0;
        width: 100%;
        height: 0.22rem;
        background-color: var(--alerta-color, #dc3545);
      }
      .modal-dialog-custom {
        --alerta-color: var(--bs-danger, #dc3545);
      }
      @keyframes fadeIn {
        from {
          opacity: 0;
          transform: translateY(-0.75rem) scale(0.98);
        }
        to {
          opacity: 1;
          transform: translateY(0) scale(1);
        }
      }
      @media (prefers-reduced-motion: reduce) {
        .modal-dialog-custom {
          animation: none;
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
  readonly textoConfirmar = input('Eliminar');
  readonly textoCancelar = input('Cancelar');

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
