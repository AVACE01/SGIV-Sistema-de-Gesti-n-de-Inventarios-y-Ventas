import { TestBed } from '@angular/core/testing';
import { Alert } from '../../Service/alert';
import { AlertHostComponent } from './alert-host.component';

describe('AlertHostComponent', () => {
  let alertService: Alert;

  beforeEach(async () => {
    vi.useFakeTimers();
    await TestBed.configureTestingModule({
      imports: [AlertHostComponent],
    }).compileComponents();

    alertService = TestBed.inject(Alert);
  });

  afterEach(() => {
    alertService.cerrarTodas();
    vi.useRealTimers();
  });

  it('renderiza las alertas activas con su tipo y mensaje', () => {
    const fixture = TestBed.createComponent(AlertHostComponent);
    alertService.success('Se actualizó con éxito');
    fixture.detectChanges();

    const element = fixture.nativeElement as HTMLElement;
    const alerta = element.querySelector('.alert-card');

    expect(alerta).toBeTruthy();
    expect(alerta?.classList.contains('alert-card--success')).toBe(true);
    expect(alerta?.textContent).toContain('Se actualizó con éxito');
    expect(alerta?.textContent).toContain('Éxito');
  });

  it('cierra la alerta al pulsar el botón de cerrar', () => {
    const fixture = TestBed.createComponent(AlertHostComponent);
    alertService.warning('Complete todos los campos');
    fixture.detectChanges();

    const element = fixture.nativeElement as HTMLElement;
    const boton = element.querySelector<HTMLButtonElement>('.alert-card__close');
    boton?.click();
    fixture.detectChanges();

    expect(element.querySelectorAll('.alert-card')).toHaveLength(0);
    expect(alertService.alertas()).toHaveLength(0);
  });

  it('elimina la alerta de la vista cuando se auto-cierra', () => {
    const fixture = TestBed.createComponent(AlertHostComponent);
    alertService.info('Mensaje temporal');
    fixture.detectChanges();

    vi.advanceTimersByTime(3000);
    fixture.detectChanges();

    const element = fixture.nativeElement as HTMLElement;
    expect(element.querySelectorAll('.alert-card')).toHaveLength(0);
  });
});
