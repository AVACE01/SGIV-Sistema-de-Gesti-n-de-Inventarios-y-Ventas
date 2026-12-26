import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { EditTipos } from './edit';

describe('EditTipos', () => {
  let component: EditTipos;
  let fixture: ComponentFixture<EditTipos>;

  beforeEach(async () => {
    localStorage.setItem('idTipo', '1');
    await TestBed.configureTestingModule({
      imports: [EditTipos],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(EditTipos);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  afterEach(() => {
    localStorage.removeItem('idTipo');
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
