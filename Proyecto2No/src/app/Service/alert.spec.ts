import { TestBed } from '@angular/core/testing';

import { Alert } from './alert';

describe('Alert', () => {
  let service: Alert;

  beforeEach(() => {
    vi.useFakeTimers();
    TestBed.configureTestingModule({});
    service = TestBed.inject(Alert);
  });

  afterEach(() => {
    service.cerrarTodas();
    vi.useRealTimers();
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('registra una alerta con su tipo, título e icono', () => {
    service.success('Se actualizó con éxito');

    expect(service.alertas()).toHaveLength(1);
    expect(service.alertas()[0]).toMatchObject({
      tipo: 'success',
      titulo: 'Éxito',
      mensaje: 'Se actualizó con éxito',
      icono: 'bi-check-circle-fill',
    });
  });

  it('asigna los tipos e iconos correspondientes a cada variante', () => {
    service.error('Fallo');
    service.warning('Complete todos los campos');
    service.info('Sesión finalizada');

    expect(service.alertas().map((a) => a.tipo)).toEqual(['danger', 'warning', 'info']);
    expect(service.alertas().map((a) => a.icono)).toEqual([
      'bi-exclamation-octagon-fill',
      'bi-exclamation-triangle-fill',
      'bi-info-circle-fill',
    ]);
  });

  it('cierra la alerta automáticamente después de 3 segundos', () => {
    service.info('Se agregó con éxito');

    vi.advanceTimersByTime(2999);
    expect(service.alertas()).toHaveLength(1);

    vi.advanceTimersByTime(1);
    expect(service.alertas()).toHaveLength(0);
  });

  it('permite cerrar una alerta manualmente', () => {
    service.error('No se pudo guardar');
    const id = service.alertas()[0].id;

    service.cerrar(id);
    expect(service.alertas()).toHaveLength(0);

    vi.advanceTimersByTime(3000);
    expect(service.alertas()).toHaveLength(0);
  });

  it('mantiene varias alertas y las cierra de forma independiente', () => {
    service.success('Primera');
    const primeraId = service.alertas()[0].id;
    vi.advanceTimersByTime(1000);
    service.warning('Segunda');

    expect(service.alertas()).toHaveLength(2);

    vi.advanceTimersByTime(2000);
    expect(service.alertas().map((a) => a.id)).not.toContain(primeraId);
    expect(service.alertas()).toHaveLength(1);

    vi.advanceTimersByTime(1000);
    expect(service.alertas()).toHaveLength(0);
  });

  it('cierra todas las alertas activas', () => {
    service.success('Una');
    service.error('Dos');

    service.cerrarTodas();
    expect(service.alertas()).toHaveLength(0);
  });
});
