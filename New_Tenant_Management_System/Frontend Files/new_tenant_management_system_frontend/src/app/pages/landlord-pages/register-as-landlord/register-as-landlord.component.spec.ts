import { ComponentFixture, TestBed } from '@angular/core/testing';

import { RegisterAsLandlordComponent } from './register-as-landlord.component';

describe('RegisterAsLandlordComponent', () => {
  let component: RegisterAsLandlordComponent;
  let fixture: ComponentFixture<RegisterAsLandlordComponent>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      declarations: [RegisterAsLandlordComponent]
    });
    fixture = TestBed.createComponent(RegisterAsLandlordComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
