import { Injectable, Renderer2, RendererFactory2 } from '@angular/core';

@Injectable({
  providedIn: 'root',
})
export class Alert {
  private renderer: Renderer2;

  constructor(rendererFactory: RendererFactory2) {
    this.renderer = rendererFactory.createRenderer(null, null);
  }

  private mostrar(mensaje: string, tipo: 'success' | 'danger' | 'warning' | 'primary') {
    let iconoId = 'info-fill';
    let clase = 'alert-primary';
    if (tipo === 'success') {
      iconoId = 'check-circle-fill';
      clase = 'alert-success';
    } else if (tipo === 'danger') {
      iconoId = 'exclamation-triangle-fill';
      clase = 'alert-danger';
    } else if (tipo === 'warning') {
      iconoId = 'exclamation-triangle-fill';
      clase = 'alert-warning';
    }

    const alertDiv = this.renderer.createElement('div');
    this.renderer.addClass(alertDiv, 'alert');
    this.renderer.addClass(alertDiv, clase);
    this.renderer.addClass(alertDiv, 'd-flex');
    this.renderer.addClass(alertDiv, 'align-items-center');
    this.renderer.addClass(alertDiv, 'position-fixed');
    this.renderer.addClass(alertDiv, 'top-0');
    this.renderer.addClass(alertDiv, 'start-50');
    this.renderer.setStyle(alertDiv, 'transform', 'translateX(-50%)');
    this.renderer.setStyle(alertDiv, 'z-index', '9999');
    this.renderer.setStyle(alertDiv, 'min-width', '300px');
    this.renderer.setAttribute(alertDiv, 'role', 'alert');

    const svg = this.renderer.createElement('svg');
    this.renderer.addClass(svg, 'bi');
    this.renderer.addClass(svg, 'flex-shrink-0');
    this.renderer.addClass(svg, 'me-2');
    this.renderer.setAttribute(svg, 'role', 'img');
    this.renderer.setAttribute(svg, 'aria-label', tipo);
    this.renderer.setStyle(svg, 'width', '20px');
    this.renderer.setStyle(svg, 'height', '20px');
    const use = this.renderer.createElement('use');
    this.renderer.setAttribute(use, 'href', `#${iconoId}`);
    this.renderer.appendChild(svg, use);
    this.renderer.appendChild(alertDiv, svg);

    const msgDiv = this.renderer.createElement('div');
    const text = this.renderer.createText(mensaje);
    this.renderer.appendChild(msgDiv, text);
    this.renderer.appendChild(alertDiv, msgDiv);

    this.renderer.appendChild(document.body, alertDiv);

    setTimeout(() => {
      if (alertDiv && alertDiv.parentNode) {
        this.renderer.removeChild(document.body, alertDiv);
      }
    }, 3000);
  }

  success(msg: string) { this.mostrar(msg, 'success'); }
  error(msg: string) { this.mostrar(msg, 'danger'); }
  warning(msg: string) { this.mostrar(msg, 'warning'); }
  info(msg: string) { this.mostrar(msg, 'primary'); }
}