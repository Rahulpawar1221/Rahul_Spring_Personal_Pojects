import { Injectable } from '@angular/core';
import { CanActivate, ActivatedRouteSnapshot, Router } from '@angular/router';
import { AuthService } from './auth.service';

@Injectable({
  providedIn: 'root'
})
export class AuthGuardService implements CanActivate {

  constructor(private authService: AuthService, private router: Router) {}

  canActivate(route: ActivatedRouteSnapshot): boolean {
    const token = this.authService.getToken();

    if (!token) {
      this.router.navigate(['/login']);
      return false;
    }

    try {
      const payload = JSON.parse(atob(token.split('.')[1]));
      const role: string = payload.role;
      const expectedRole: string = route.data['role'];

      if (expectedRole && role !== expectedRole) {
        this.router.navigate(['/unauthorized']);
        return false;
      }

      // Check token expiry
      const exp = payload.exp * 1000;
      if (Date.now() > exp) {
        this.authService.clearSession();
        this.router.navigate(['/login']);
        return false;
      }

      return true;
    } catch {
      this.authService.clearSession();
      this.router.navigate(['/login']);
      return false;
    }
  }
}