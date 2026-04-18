import { ComponentFixture, TestBed } from '@angular/core/testing';

import { LandlordServicesComponent } from './landlord-services.component';

describe('LandlordServicesComponent', () => {
  let component: LandlordServicesComponent;
  let fixture: ComponentFixture<LandlordServicesComponent>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      declarations: [LandlordServicesComponent]
    });
    fixture = TestBed.createComponent(LandlordServicesComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
