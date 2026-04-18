import { ComponentFixture, TestBed } from '@angular/core/testing';

import { TenantLoginRegisterPageComponent } from './tenant-login-register-page.component';

describe('TenantLoginRegisterPageComponent', () => {
  let component: TenantLoginRegisterPageComponent;
  let fixture: ComponentFixture<TenantLoginRegisterPageComponent>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      declarations: [TenantLoginRegisterPageComponent]
    });
    fixture = TestBed.createComponent(TenantLoginRegisterPageComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
