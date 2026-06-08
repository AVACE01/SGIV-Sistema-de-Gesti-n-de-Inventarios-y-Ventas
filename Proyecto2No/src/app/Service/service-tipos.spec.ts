import { TestBed } from '@angular/core/testing';

import { ServiceTipos } from './service-tipos';

describe('ServiceTipos', () => {
  let service: ServiceTipos;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ServiceTipos);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
