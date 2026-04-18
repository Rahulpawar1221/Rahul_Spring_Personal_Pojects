import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class AuthService {

  private BASE_URL = 'http://localhost:8080/api/user';

  // ── localStorage keys ─────────────────────────────────────────────
  private TOKEN_KEY    = 'tms_token';
  private USERNAME_KEY = 'tms_username';
  private ROLE_KEY     = 'tms_role';

  constructor(private http: HttpClient) {}

  // ── Register ──────────────────────────────────────────────────────
  register(username: string, email: string, password: string): Observable<any> {
    return this.http.post(`${this.BASE_URL}/register`,
      { username, email, password },
      { observe: 'response', responseType: 'text' }
      
    );
  }

  // ── Verify OTP ────────────────────────────────────────────────────
  verifyOtp(email: string, otp: string): Observable<string> {
  const params = new HttpParams()
    .set('email', email)
    .set('otp', otp);

  return this.http.post(`${this.BASE_URL}/verify-otp`, null, {
    params,
    responseType: 'text'
  });
}

  // ── Login ─────────────────────────────────────────────────────────
  login(username: string, password: string): Observable<string> {
    return this.http.post(`${this.BASE_URL}/login`,
      { username, password },
      { responseType: 'text' }
    );
  }

  // ── Forgot Username ───────────────────────────────────────────────
  forgotUsername(email: string): Observable<string> {
    const params = new HttpParams().set('email', email);
    return this.http.post(`${this.BASE_URL}/forgot-username`, null, { params, responseType: 'text' });
  }

  // ── Forgot Password ───────────────────────────────────────────────
  forgotPassword(usernameOrEmail: string): Observable<string> {
    const params = new HttpParams().set('usernameOrEmail', usernameOrEmail);
    return this.http.post(`${this.BASE_URL}/forgot-password`, null, { params, responseType: 'text' });
  }

  // ── Verify Forgot Password OTP ────────────────────────────────────
  verifyForgotPasswordOtp(usernameOrEmail: string, otp: string): Observable<any> {
  const params = new HttpParams()
    .set('usernameOrEmail', usernameOrEmail)
    .set('otp', otp);

  return this.http.post(`${this.BASE_URL}/verify-forgot-password-otp`, null, {
    params
  });
}

  // ── Reset Password ────────────────────────────────────────────────
  resetPassword(resetToken: string, newPassword: string): Observable<string> {
  return this.http.put(`${this.BASE_URL}/reset-password`,
    {
      resetToken,
      newPassword
    },
    { responseType: 'text' }
  );
}

  // ═══════════════════════════════════════════════════════════════════
  //  TOKEN MANAGEMENT — single source of truth
  // ═══════════════════════════════════════════════════════════════════

  /**
   * Call this after a successful login.
   * Backend returns: "Token:- <jwt>"
   * We strip the prefix, decode the JWT, and store 3 clean keys only:
   *   tms_token    → the raw JWT string
   *   tms_username → extracted from JWT subject
   *   tms_role     → extracted from JWT role claim
   */
  saveSession(tokenResponse: string): void {
    // Strip "Token:- " prefix
    const jwt = tokenResponse.replace('Token:- ', '').trim();
    const data = this.decodeJwt(jwt);

    if (!data) return;

    // Clear any stale data first
    this.clearSession();

    localStorage.setItem(this.TOKEN_KEY,    jwt);
    localStorage.setItem(this.USERNAME_KEY, data.username);
    localStorage.setItem(this.ROLE_KEY,     data.role);
  }

  getToken(): string | null {
    return localStorage.getItem(this.TOKEN_KEY);
  }

  getUsername(): string | null {
    return localStorage.getItem(this.USERNAME_KEY);
  }

  getRole(): string | null {
    return localStorage.getItem(this.ROLE_KEY);
  }

  clearSession(): void {
    localStorage.removeItem(this.TOKEN_KEY);
    localStorage.removeItem(this.USERNAME_KEY);
    localStorage.removeItem(this.ROLE_KEY);
  }

  // ── JWT decode helper ─────────────────────────────────────────────
  private decodeJwt(jwt: string): { username: string; role: string } | null {
    try {
      const payload = JSON.parse(atob(jwt.split('.')[1]));
      return {
        username: payload.sub,
        role:     payload.role
      };
    } catch {
      return null;
    }
  }

  // ── Extract from raw login response (used in component) ───────────
  extractTokenData(tokenResponse: string): { username: string; role: string } | null {
    const jwt = tokenResponse.replace('Token:- ', '').trim();
    return this.decodeJwt(jwt);
  }

  // ── Check if session is still valid ──────────────────────────────
  isLoggedIn(): boolean {
    const token = this.getToken();
    if (!token) return false;
    try {
      const payload = JSON.parse(atob(token.split('.')[1]));
      return Date.now() < payload.exp * 1000;
    } catch {
      return false;
    }
  }
}