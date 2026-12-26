import { Injectable, signal } from '@angular/core';

export type AlertTipo = 'success' | 'danger' | 'warning' | 'info';

export interface Alerta {
  readonly id: number;
  readonly tipo: AlertTipo;
  readonly titulo: string;
  readonly mensaje: string;
  readonly icono: string;
}

const ICONOS: Record<AlertTipo, string> = {
  success: 'bi-check-circle-fill',
  danger: 'bi-exclamation-octagon-fill',
  warning: 'bi-exclamation-triangle-fill',
  info: 'bi-info-circle-fill',
};

const TITULOS: Record<AlertTipo, string> = {
  success: 'Éxito',
  danger: 'Error',
  warning: 'Atención',
  info: 'Información',
};

const DURACION_MS = 3000;

@Injectable({
  providedIn: 'root',
})
export class Alert {
  private readonly _alertas = signal<Alerta[]>([]);
  readonly alertas = this._alertas.asReadonly();

  private siguienteId = 0;
  private readonly temporizadores = new Map<number, ReturnType<typeof setTimeout>>();

  success(mensaje: string, titulo = TITULOS.success): void {
    this.mostrar(mensaje, 'success', titulo);
  }

  error(mensaje: string, titulo = TITULOS.danger): void {
    this.mostrar(mensaje, 'danger', titulo);
  }

  warning(mensaje: string, titulo = TITULOS.warning): void {
    this.mostrar(mensaje, 'warning', titulo);
  }

  info(mensaje: string, titulo = TITULOS.info): void {
    this.mostrar(mensaje, 'info', titulo);
  }

  cerrar(id: number): void {
    const temporizador = this.temporizadores.get(id);
    if (temporizador !== undefined) {
      clearTimeout(temporizador);
      this.temporizadores.delete(id);
    }

    this._alertas.update((alertas) => alertas.filter((alerta) => alerta.id !== id));
  }

  cerrarTodas(): void {
    this.temporizadores.forEach((temporizador) => clearTimeout(temporizador));
    this.temporizadores.clear();
    this._alertas.set([]);
  }

  private mostrar(mensaje: string, tipo: AlertTipo, titulo: string): void {
    const id = ++this.siguienteId;
    const alerta: Alerta = {
      id,
      tipo,
      titulo,
      mensaje,
      icono: ICONOS[tipo],
    };

    this._alertas.update((alertas) => [...alertas, alerta]);

    const temporizador = setTimeout(() => this.cerrar(id), DURACION_MS);
    this.temporizadores.set(id, temporizador);
  }
}
