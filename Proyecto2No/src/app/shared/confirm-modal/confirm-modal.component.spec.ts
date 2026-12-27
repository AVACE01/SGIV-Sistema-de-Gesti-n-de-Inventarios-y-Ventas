import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ConfirmModalComponent } from './confirm-modal.component';

describe('ConfirmModalComponent', () => {
  let fixture: ComponentFixture<ConfirmModalComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ConfirmModalComponent],
    }).compileComponents();
    fixture = TestBed.createComponent(ConfirmModalComponent);
    fixture.detectChanges();
  });

  it('no renderiza el diálogo cuando mostrar es false', () => {
    expect(fixture.nativeElement.querySelector('[role="dialog"]')).toBeNull();
  });

  it('renderiza con role dialog, aria-modal y emite confirmar/cancelar', () => {
    const confirmar = vi.fn();
    const cancelar = vi.fn();
    fixture.componentRef.setInput('mostrar', true);
    fixture.componentRef.setInput('titulo', 'Eliminar producto');
    fixture.componentInstance.confirmar.subscribe(confirmar);
    fixture.componentInstance.cancelar.subscribe(cancelar);
    fixture.detectChanges();

    const dialogo = fixture.nativeElement.querySelector('[role="dialog"]') as HTMLElement;
    expect(dialogo).not.toBeNull();
    expect(dialogo.getAttribute('aria-modal')).toBe('true');
    expect(fixture.nativeElement.textContent).toContain('Eliminar producto');

    const botones = fixture.nativeElement.querySelectorAll(
      '.modal-card__actions button',
    ) as NodeListOf<HTMLButtonElement>;
    botones[0].click();
    expect(cancelar).toHaveBeenCalled();
    botones[1].click();
    expect(confirmar).toHaveBeenCalled();
  });

  it('emite cancelar al pulsar Escape', () => {
    const cancelar = vi.fn();
    fixture.componentRef.setInput('mostrar', true);
    fixture.componentInstance.cancelar.subscribe(cancelar);
    fixture.detectChanges();

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
    expect(cancelar).toHaveBeenCalled();
  });
});
