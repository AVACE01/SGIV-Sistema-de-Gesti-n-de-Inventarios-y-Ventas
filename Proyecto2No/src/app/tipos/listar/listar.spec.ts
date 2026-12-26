import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { Listartipos } from './listar';

describe('Listartipos', () => {
  let component: Listartipos;
  let fixture: ComponentFixture<Listartipos>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Listartipos],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(Listartipos);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
