import { NgModule } from '@angular/core';
import { BrowserModule } from '@angular/platform-browser';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';
import { HttpClientModule } from '@angular/common/http';
import { CommonModule } from '@angular/common';

import { AppRoutingModule } from './app-routing.module';
import { AppComponent } from './app.component';

// ── Dashboards ──────────────────────────────────────────────────────
// NOTE: The file admin-dashboard.component.ts exports SuperAdminDashboardComponent
// so we import it by its correct exported name from that file path.
import { SuperAdminDashboardComponent } from './dashboards/super-admin-dashboard/super-admin-dashboard.component';
import { LandlordDashboardComponent }   from './dashboards/landlord-dashboard/landlord-dashboard.component';
import { TenantDashboardComponent }     from './dashboards/tenant-dashboard/tenant-dashboard.component';

// ── Pages ───────────────────────────────────────────────────────────
import { UnAuthorizedPageComponent }          from './pages/un-authorized-page/un-authorized-page.component';
import { LandingPageComponent }               from './pages/landing-page/landing-page.component';
import { TenantLoginRegisterPageComponent }   from './pages/tenant-login-register-page/tenant-login-register-page.component';
import { RegisterAsLandlordComponent }        from './pages/landlord-pages/register-as-landlord/register-as-landlord.component';
import { TrackLandlordApplicationComponent }  from './pages/landlord-pages/track-landlord-application/track-landlord-application.component';
import { LandlordServicesComponent }          from './pages/landlord-pages/landlord-services/landlord-services.component';
import { AdminDashboardComponent } from './dashboards/admin-dashboard/admin-dashboard.component';

@NgModule({
  declarations: [
    AppComponent,
    SuperAdminDashboardComponent,       // ← correct exported class name
    LandlordDashboardComponent,
    TenantDashboardComponent,
    UnAuthorizedPageComponent,
    LandingPageComponent,
    TenantLoginRegisterPageComponent,
    RegisterAsLandlordComponent,
    TrackLandlordApplicationComponent,
    LandlordServicesComponent,
    AdminDashboardComponent
  ],
  imports: [
    BrowserModule,
    CommonModule,       
    AppRoutingModule,   
    FormsModule,        
    HttpClientModule,
    ReactiveFormsModule
  ],
  providers: [],
  bootstrap: [AppComponent]
})
export class AppModule { }