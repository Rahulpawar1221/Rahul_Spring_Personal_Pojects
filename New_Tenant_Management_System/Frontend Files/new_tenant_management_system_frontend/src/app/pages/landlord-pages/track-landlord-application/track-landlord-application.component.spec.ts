import { ComponentFixture, TestBed } from '@angular/core/testing';

import { TrackLandlordApplicationComponent } from './track-landlord-application.component';

describe('TrackLandlordApplicationComponent', () => {
  let component: TrackLandlordApplicationComponent;
  let fixture: ComponentFixture<TrackLandlordApplicationComponent>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      declarations: [TrackLandlordApplicationComponent]
    });
    fixture = TestBed.createComponent(TrackLandlordApplicationComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
