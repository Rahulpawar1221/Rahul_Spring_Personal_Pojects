import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { AuthGuardService } from './services/auth-guard.service';

import { LandingPageComponent }               from './pages/landing-page/landing-page.component';
import { TenantLoginRegisterPageComponent }   from './pages/tenant-login-register-page/tenant-login-register-page.component';
import { UnAuthorizedPageComponent }          from './pages/un-authorized-page/un-authorized-page.component';
import { TenantDashboardComponent }           from './dashboards/tenant-dashboard/tenant-dashboard.component';

// ── IMPORTANT: The file at admin-dashboard/admin-dashboard.component.ts
//    exports class SuperAdminDashboardComponent — use that name here.
import { SuperAdminDashboardComponent }       from './dashboards/super-admin-dashboard/super-admin-dashboard.component';
import { LandlordDashboardComponent }         from './dashboards/landlord-dashboard/landlord-dashboard.component';
import { SuperAdminDashboardComponent as RealSuperAdminDashboardComponent } from './dashboards/super-admin-dashboard/super-admin-dashboard.component';

import { LandlordServicesComponent }          from './pages/landlord-pages/landlord-services/landlord-services.component';
import { TrackLandlordApplicationComponent }  from './pages/landlord-pages/track-landlord-application/track-landlord-application.component';
import { RegisterAsLandlordComponent }        from './pages/landlord-pages/register-as-landlord/register-as-landlord.component';
import { AdminDashboardComponent } from './dashboards/admin-dashboard/admin-dashboard.component';

const routes: Routes = [

  // ── Public routes ────────────────────────────────────────────────
  { path: '',           component: LandingPageComponent },
  { path: 'login',      component: TenantLoginRegisterPageComponent },
  { path: 'unauthorized', component: UnAuthorizedPageComponent },

  // ── Role-protected dashboards ────────────────────────────────────
  {
    path: 'tenant/dashboard',
    component: TenantDashboardComponent,
    canActivate: [AuthGuardService],
    data: { role: 'TENANT' }
  },
  {
    path: 'landlord/dashboard',
    component: LandlordDashboardComponent,
    canActivate: [AuthGuardService],
    data: { role: 'LANDLORD' }
  },
  {
    path: 'admin/dashboard',
    component: AdminDashboardComponent,   // ← was AdminDashboardComponent (didn't exist)
    canActivate: [AuthGuardService],
    data: { role: 'ADMIN' }
  },
  {
    path: 'super-admin/dashboard',
    component: SuperAdminDashboardComponent,
    canActivate: [AuthGuardService],
    data: { role: 'SUPER_ADMIN' }
  },

  // ── Landlord pages ───────────────────────────────────────────────
  { path: 'landlord-services',           component: LandlordServicesComponent },
  { path: 'landlord/register',           component: RegisterAsLandlordComponent },
  { path: 'landlord/track-application',  component: TrackLandlordApplicationComponent },

  // ── Fallback ─────────────────────────────────────────────────────
  { path: '**', redirectTo: '' },
];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule]
})
export class AppRoutingModule { }