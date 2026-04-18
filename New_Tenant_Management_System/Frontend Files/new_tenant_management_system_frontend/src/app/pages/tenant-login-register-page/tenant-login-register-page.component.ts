import { Component, OnDestroy, OnInit } from '@angular/core';
import { Router, ActivatedRoute } from '@angular/router';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { AuthService } from '../../services/auth.service';

type Screen =
  | 'LOGIN'
  | 'SEND_OTP'
  | 'VERIFY_OTP'
  | 'COMPLETE_REGISTRATION'
  | 'FORGOT_CHOICE'
  | 'FORGOT_USERNAME'
  | 'FORGOT_PASSWORD'
  | 'FORGOT_PASSWORD_OTP'
  | 'RESET_PASSWORD';

@Component({
  selector: 'app-tenant-login-register-page',
  templateUrl: './tenant-login-register-page.component.html',
  styleUrls: ['./tenant-login-register-page.component.css']
})
export class TenantLoginRegisterPageComponent implements OnInit, OnDestroy {

  currentScreen: Screen = 'LOGIN';

  // ── Screen 1: Send OTP ───────────────────────────────────────────
  sendOtpEmail = '';
  sendOtpLoading = false;

  // ── Screen 2: Verify OTP ─────────────────────────────────────────
  otpDigits: string[] = ['', '', '', '', '', ''];
  otpTimerSeconds = 180;
  otpTimerDisplay = '03:00';
  otpExpired = false;
  resendLoading = false;
  resendLimitReached = false;
  private otpTimerInterval: any;

  // ── Screen 3: Complete Registration ──────────────────────────────
  regUsername = '';
  regPassword = '';
  regConfirmPassword = '';
  showRegPassword = false;
  showRegConfirmPassword = false;
  regLoading = false;

  // ── Login ─────────────────────────────────────────────────────────
  loginUsername = '';
  loginPassword = '';
  showLoginPassword = false;

  // ── Forgot Username ───────────────────────────────────────────────
  forgotUsernameEmail = '';

  // ── Forgot Password ───────────────────────────────────────────────
  forgotPasswordInput = '';
  fpCooldownSeconds = 0;
  fpCooldownDisplay = '';
  private fpCooldownInterval: any;

  // ── Forgot Password OTP ───────────────────────────────────────────
  fpOtpDigits: string[] = ['', '', '', '', '', ''];
  fpOtpTimerSeconds = 300;
  fpOtpTimerDisplay = '05:00';
  fpOtpExpired = false;
  private fpOtpTimerInterval: any;

  // ── Reset Password ────────────────────────────────────────────────
  newPassword = '';
  confirmNewPassword = '';
  showNewPassword = false;
  showConfirmNewPassword = false;
  private resetToken = '';

  // ── Shared ────────────────────────────────────────────────────────
  isLoading = false;
  message = '';
  messageType: 'success' | 'error' | 'info' | '' = '';
  animating = false;

  pendingEmail = '';
  private pendingFpIdentifier = '';
  private BASE = 'http://localhost:8080/api/user';

  // ── Add this new property near the other shared state properties ──
  landlordPending = false;

  constructor(
    private http: HttpClient,
    private authService: AuthService,
    public router: Router,
    private route: ActivatedRoute
  ) {}

  ngOnInit(): void {
    const regToken = localStorage.getItem('registration_token');
    const regEmail = localStorage.getItem('registration_email');

    if (regToken && regEmail) {
      this.pendingEmail = regEmail;
      this.switchScreen('COMPLETE_REGISTRATION');
      return;
    }
    const storedResetToken = sessionStorage.getItem('reset_token');
    if (storedResetToken) {
       this.resetToken = storedResetToken;
      }

    this.route.queryParams.subscribe(params => {
      if (params['screen'] === 'register') {
        this.switchScreen('SEND_OTP');
      }
    });
  }

  ngOnDestroy(): void {
    this.clearOtpTimer();
    this.clearFpOtpTimer();
    this.clearFpCooldown();
  }

  switchScreen(screen: Screen): void {
    this.animating = true;
    this.clearMessage();
    this.landlordPending = false;
    
    this.clearOtpTimer();
    this.clearFpOtpTimer();
    this.clearFpCooldown();

    if (screen === 'LOGIN' || screen === 'SEND_OTP') {
      localStorage.removeItem('registration_token');
      localStorage.removeItem('registration_email');
    }

    setTimeout(() => {
      this.currentScreen = screen;
      this.animating = false;
    }, 300);
  }

  // ═══════════════════════════════════════════════════════════════
  //  SCREEN 1 — SEND OTP
  // ═══════════════════════════════════════════════════════════════

  onSendOtp(): void {
    this.clearMessage();
    if (!this.sendOtpEmail.trim() || !this.isValidEmail(this.sendOtpEmail)) {
      this.setMessage('Please enter a valid email address.', 'error'); return;
    }
    this.sendOtpLoading = true;

    this.http.post(`${this.BASE}/send-otp`, null, {
        params: {
        email: this.sendOtpEmail.trim().toLowerCase()
    },
      observe: 'response',
      responseType: 'text'
    }).subscribe({
      next: (response: any) => {
        this.sendOtpLoading = false;
        const status: number = response.status;
        const body: string = (response.body ?? '').toString();
        this.pendingEmail = this.sendOtpEmail.trim().toLowerCase();

        if (body.includes('COMPLETE_REGISTRATION')) {
          // Email already verified — skip to step 3
          this.setMessage('Your email is already verified! Please complete your registration.', 'info');
          setTimeout(() => this.switchScreen('COMPLETE_REGISTRATION'), 1200);
          return;
        }

        if (status === 202) {
          // OTP still valid in DB
          const remaining = this.extractTrailingNumber(body, 180);
          this.setMessage('An OTP was already sent and is still valid. Please check your inbox.', 'info');
          this.otpDigits = ['', '', '', '', '', ''];
          this.resendLimitReached = false;
          this.startOtpTimer(remaining > 0 ? remaining : 180);
          setTimeout(() => {
            this.switchScreen('VERIFY_OTP');
            setTimeout(() => this.focusOtpBox('otp', 0), 350);
          }, 1500);
          return;
        }

        // 201 OTP_SENT or 200 OTP_RESENT
        this.otpDigits = ['', '', '', '', '', ''];
        this.resendLimitReached = false;
        this.startOtpTimer(180);
        setTimeout(() => {
          this.switchScreen('VERIFY_OTP');
          setTimeout(() => this.focusOtpBox('otp', 0), 350);
        }, 800);
      },
      error: (err: HttpErrorResponse) => {
        this.sendOtpLoading = false;
        if (err.status === 429) {
          this.resendLimitReached = true;
          this.setMessage('OTP resend limit reached (max 3 attempts). Please try again after 24 hours.', 'error');
        } else {
          this.setMessage(err.error || 'Failed to send OTP. Please try again.', 'error');
        }
      }
    });
  }

  // ═══════════════════════════════════════════════════════════════
  //  SCREEN 2 — VERIFY OTP
  // ═══════════════════════════════════════════════════════════════

  onVerifyOtp(): void {
    const otp = this.otpDigits.join('');

    // ✅ FIX #5
    if (!/^\d{6}$/.test(otp)) {
      this.setMessage('Invalid OTP format.', 'error');
      return;
    }

    this.isLoading = true;
    this.clearMessage();

    this.http.post(`${this.BASE}/verify-otp`, null, {
        params: {
        email: this.pendingEmail,
        otp: otp
    },
      responseType: 'text'
    }).subscribe({
      next: (res: string) => {
        this.isLoading = false;
        this.clearOtpTimer();

        const tokenMatch = res.match(/OTP_VERIFIED:(.*)$/);
        if (tokenMatch) {
          localStorage.setItem('registration_token', tokenMatch[1]);
          localStorage.setItem('registration_email', this.pendingEmail); // ✅ FIX #3
        }

        this.setMessage('Email verified! Continue registration.', 'success');
        setTimeout(() => this.switchScreen('COMPLETE_REGISTRATION'), 1200);
      },
      error: (err: HttpErrorResponse) => {
        this.isLoading = false;
        this.setMessage(err.error || 'Invalid OTP.', 'error');
      }
    });
  }

  onResendOtp(): void {
    if (!this.otpExpired || this.resendLoading || this.resendLimitReached) return;
    this.resendLoading = true; this.clearMessage();

    this.http.post(`${this.BASE}/send-otp`, null, {
         params: {
         email: this.pendingEmail
     },
        observe: 'response',
        responseType: 'text'
     }).subscribe({
      next: (response: any) => {
        this.resendLoading = false;
        if (response.status === 429) {
          this.resendLimitReached = true;
          this.setMessage('OTP resend limit reached. Please try again after 24 hours.', 'error');
          return;
        }
        // Clear boxes and restart
        this.otpDigits = ['', '', '', '', '', ''];
        for (let i = 0; i < 6; i++) {
          const el = document.getElementById(`otp-${i}`) as HTMLInputElement;
          if (el) { el.value = ''; el.classList.remove('filled'); }
        }
        this.setMessage('OTP resent to your email.', 'info');
        this.startOtpTimer(180);
        setTimeout(() => this.focusOtpBox('otp', 0), 100);
      },
      error: (err: HttpErrorResponse) => {
        this.resendLoading = false;
        if (err.status === 429) {
          this.resendLimitReached = true;
          this.setMessage('OTP resend limit reached. Please try again after 24 hours.', 'error');
        } else {
          this.setMessage(err.error || 'Failed to resend OTP.', 'error');
        }
      }
    });
  }

  startOtpTimer(initialSeconds: number = 180): void {
    this.clearOtpTimer();
    this.otpTimerSeconds = initialSeconds;
    this.otpExpired = false;
    this.updateOtpDisplay();
    this.otpTimerInterval = setInterval(() => {
      this.otpTimerSeconds--;
      this.updateOtpDisplay();
      if (this.otpTimerSeconds <= 0) { this.clearOtpTimer(); this.otpExpired = true; }
    }, 1000);
  }

  private updateOtpDisplay(): void {
    const m = Math.floor(this.otpTimerSeconds / 60);
    const s = this.otpTimerSeconds % 60;
    this.otpTimerDisplay = `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
  }

  private clearOtpTimer(): void {
    if (this.otpTimerInterval) { clearInterval(this.otpTimerInterval); this.otpTimerInterval = null; }
  }

  getOtpProgress(): number { return (this.otpTimerSeconds / 180) * 100; }

  // ═══════════════════════════════════════════════════════════════
  //  SCREEN 3 — COMPLETE REGISTRATION
  // ═══════════════════════════════════════════════════════════════
  passwordRegex = /^(?=.*[A-Z])(?=.*\d)(?=.*[!@#$%^&*()]).{6,}$/;
  get regValid(): boolean {
  const username = this.regUsername?.trim();
  const password = this.regPassword;
  
  return !!(
    username &&
    username.length >= 6 &&
    password &&
    this.passwordRegex.test(password) &&
    password === this.regConfirmPassword
  );
}

  // COMPLETE REGISTRATION
  onCompleteRegistration(): void {
  this.clearMessage();

  // ✅ FIX #2
  const regToken = localStorage.getItem('registration_token');
  if (!regToken) {
    this.setMessage('Session expired. Verify email again.', 'error');
    this.switchScreen('SEND_OTP');
    return;
  }

  // ✅ ADD THIS (new variables + regex)
  const username = this.regUsername.trim();
  const password = this.regPassword;
  const passwordRegex = /^(?=.*[A-Z])(?=.*\d)(?=.*[!@#$%^&*()]).{6,}$/;

  if (!username || username.length < 6) {
    this.setMessage('Username must be at least 6 characters long.', 'error');
    return;
  }

  if (!this.passwordRegex.test(password)) {
    this.setMessage(
      'Password must have at least 6 characters, one uppercase letter, one number, and one special character.',
      'error'
    );
    return;
  }

  if (password !== this.regConfirmPassword) {
    this.setMessage('Passwords do not match.', 'error');
    return;
  }

  this.regLoading = true;

  this.http.post(`${this.BASE}/complete-registration`,
    {
      username: username,
      password: password
    },
    {
      headers: {
        Authorization: `Bearer ${regToken}`,
        'Content-Type': 'application/json'
      },
      responseType: 'text'
    }
  ).subscribe({
    next: () => {
      this.regLoading = false;

      // ✅ FIX #4
      localStorage.removeItem('registration_token');
      localStorage.removeItem('registration_email');

      this.setMessage('Registration complete! Redirecting...', 'success');
      setTimeout(() => this.switchScreen('LOGIN'), 1800);
    },
    error: (err: HttpErrorResponse) => {
      this.regLoading = false;

      if (err.status === 410) {
        localStorage.removeItem('registration_token');
        this.setMessage('Session expired. Please verify your email again.', 'error');
        this.switchScreen('SEND_OTP');
        return;
      }

      // ✅ ADD THIS (mapping)
      switch (err.error) {
        case 'USERNAME_TAKEN':
          this.setMessage('Username already exists.', 'error');
          break;
        case 'INVALID_PASSWORD':
          this.setMessage('Password format is invalid.', 'error');
          break;
        case 'INVALID_USERNAME':
          this.setMessage('Username must be at least 6 characters.', 'error');
          break;
        default:
          this.setMessage(err.error || 'Registration failed.', 'error');
      }
    }
  });
}

  // ═══════════════════════════════════════════════════════════════
  //  OTP INPUT HANDLING
  // ═══════════════════════════════════════════════════════════════

  onOtpInput(event: Event, index: number, digits: string[], prefix: string): void {
    const input = event.target as HTMLInputElement;
    const raw = input.value.replace(/\D/g, '');
    const char = raw.length > 0 ? raw[raw.length - 1] : '';
    digits[index] = char;
    input.value = char;
    if (char) { input.classList.add('filled'); } else { input.classList.remove('filled'); }
    if (char && index < 5) {
      setTimeout(() => {
        const next = document.getElementById(`${prefix}-${index + 1}`) as HTMLInputElement;
        if (next) { next.focus(); next.select(); }
      }, 0);
    }
  }

  onOtpKeydown(event: KeyboardEvent, index: number, prefix: string): void {
    const digits = prefix === 'otp' ? this.otpDigits : this.fpOtpDigits;
    if (event.key === 'Backspace') {
      if (digits[index]) {
        digits[index] = '';
        const input = document.getElementById(`${prefix}-${index}`) as HTMLInputElement;
        if (input) { input.value = ''; input.classList.remove('filled'); }
      } else if (index > 0) {
        digits[index - 1] = '';
        setTimeout(() => {
          const prev = document.getElementById(`${prefix}-${index - 1}`) as HTMLInputElement;
          if (prev) { prev.value = ''; prev.classList.remove('filled'); prev.focus(); }
        }, 0);
      }
      event.preventDefault();
    }
    if (event.key === 'ArrowLeft' && index > 0)
      (document.getElementById(`${prefix}-${index - 1}`) as HTMLInputElement)?.focus();
    if (event.key === 'ArrowRight' && index < 5)
      (document.getElementById(`${prefix}-${index + 1}`) as HTMLInputElement)?.focus();
  }

  onOtpPaste(event: ClipboardEvent, prefix: string): void {
    event.preventDefault();
    const pasted = event.clipboardData?.getData('text').replace(/\D/g, '').slice(0, 6) || '';
    const digits = prefix === 'otp' ? this.otpDigits : this.fpOtpDigits;
    digits.fill('');
    for (let i = 0; i < 6; i++) {
      const el = document.getElementById(`${prefix}-${i}`) as HTMLInputElement;
      if (el) { el.value = ''; el.classList.remove('filled'); }
    }
    pasted.split('').forEach((ch, i) => {
      if (i < 6) {
        digits[i] = ch;
        const el = document.getElementById(`${prefix}-${i}`) as HTMLInputElement;
        if (el) { el.value = ch; el.classList.add('filled'); }
      }
    });
    const focusIdx = Math.min(pasted.length, 5);
    setTimeout(() => { (document.getElementById(`${prefix}-${focusIdx}`) as HTMLInputElement)?.focus(); }, 0);
  }

  onOtpFocus(event: FocusEvent): void { (event.target as HTMLInputElement).select(); }

  // ═══════════════════════════════════════════════════════════════
  //  LOGIN
  // ═══════════════════════════════════════════════════════════════

  // LOGIN
  onLogin(): void {
    this.clearMessage();
    this.landlordPending = false;

    if (!this.loginUsername.trim() || !this.loginPassword.trim()) {
        this.setMessage('Please enter username/email and password.', 'error');
        return;
    }

    this.isLoading = true;
    this.authService.login(
        this.loginUsername.trim(),
        this.loginPassword.trim()
    ).subscribe({
        next: (res: string) => {
            this.isLoading = false;
            this.authService.saveSession(res);
            const data = this.authService.extractTokenData(res);
            if (!data) return;
            this.redirectByRole(data.role);
        },
        error: (err: HttpErrorResponse) => {
            this.isLoading = false;
            const body = err.error || '';

            switch (body) {
                case 'REDIRECT_VERIFY_OTP':
                    this.setMessage('Your email is not verified. Please verify your OTP.', 'error');
                    this.pendingEmail = this.loginUsername.trim();
                    setTimeout(() => this.switchScreen('VERIFY_OTP'), 1500);
                    break;

                case 'REDIRECT_SEND_OTP':
                    this.setMessage('Your email is not verified. Redirecting to verification.', 'error');
                    this.sendOtpEmail = this.loginUsername.trim();
                    setTimeout(() => this.switchScreen('SEND_OTP'), 1500);
                    break;

                case 'REGISTRATION_INCOMPLETE':
                    this.setMessage('Please complete your registration first.', 'error');
                    setTimeout(() => this.switchScreen('COMPLETE_REGISTRATION'), 1500);
                    break;

                case 'COMPLETE_LANDLORD_DETAILS':
                    this.setMessage('Your landlord registration is incomplete. Redirecting...', 'info');
                    setTimeout(() => {
                    // Store email so register component resumes at submit-details screen
                    localStorage.setItem('landlord_registration_email', this.loginUsername.trim());
                    this.router.navigate(['/landlord/register']);
                    }, 2000);
                    break;

                case 'LANDLORD_NOT_APPROVED':
                    this.landlordPending = true;
                    break;

                default:
                    this.setMessage(err.error || 'Login failed. Please try again.', 'error');
            }
        }
    });
}

  private redirectByRole(role: string): void {
    switch (role) {
      case 'SUPER_ADMIN': this.router.navigate(['/super-admin/dashboard']); break;
      case 'ADMIN':       this.router.navigate(['/admin/dashboard']); break;
      case 'LANDLORD':    this.router.navigate(['/landlord/dashboard']); break;
      case 'TENANT':      this.router.navigate(['/tenant/dashboard']); break;
      default:            this.router.navigate(['/unauthorized']); break;
    }
  }

  // ═══════════════════════════════════════════════════════════════
  //  FORGOT USERNAME
  // ═══════════════════════════════════════════════════════════════

  onForgotUsername(): void {
    this.clearMessage();
    if (!this.forgotUsernameEmail.trim() || !this.isValidEmail(this.forgotUsernameEmail)) {
      this.setMessage('Please enter a valid email address.', 'error'); return;
    }
    this.isLoading = true;
    this.authService.forgotUsername(this.forgotUsernameEmail.trim()).subscribe({
      next: () => {
        this.isLoading = false;
        this.setMessage('If this email is registered, your username will be sent shortly.','info');
        this.forgotUsernameEmail = '';
        setTimeout(() => this.switchScreen('LOGIN'), 2500);
      },
      error: (err: HttpErrorResponse) => {
        this.isLoading = false;
        this.setMessage(err.error || 'No account found with this email.', 'error');
      }
    });
  }

  // ═══════════════════════════════════════════════════════════════
  //  FORGOT PASSWORD
  // ═══════════════════════════════════════════════════════════════

  onForgotPasswordSendOtp(): void {
  this.clearMessage();

  if (this.fpCooldownSeconds > 0) 
    { this.setMessage('Please wait before requesting another OTP.', 'info')
      return;
  }

  if (!this.forgotPasswordInput.trim()) {
    this.setMessage('Please enter your username or email.', 'error');
    return;
  }

  const input = this.forgotPasswordInput.trim().toLowerCase();
  this.pendingFpIdentifier = input;
  this.isLoading = true;
  this.authService.forgotPassword(input).subscribe({
  next: () => {
    this.isLoading = false;

    // ✅ IMPORTANT — backend always returns generic response
    this.setMessage('If this email is registered, you will receive an OTP shortly.','info');

    this.clearFpCooldown();
    this.fpOtpDigits = ['', '', '', '', '', ''];
    this.startFpOtpTimer();

    this.switchScreen('FORGOT_PASSWORD_OTP');
    setTimeout(() => this.focusOtpBox('fpotp', 0), 350);
  },
  error: (err: HttpErrorResponse) => {
  this.isLoading = false;

  if (err.status === 429) {

    const msg = (err.error || '').toLowerCase();

    // 🔥 DIFFERENTIATE CASES
    if (msg.includes('already sent')) {
      this.setMessage('OTP already sent. Please check your email.', 'info');
      this.startFpOtpTimer(); // resume timer UX
    } else if (msg.includes('blocked')) {
      this.setMessage(err.error, 'error');
      this.startFpCooldown(300);
    } else {
      this.setMessage(err.error, 'error');
      this.startFpCooldown(300);
    }

    return;
  }

  this.setMessage(err.error || 'Something went wrong.', 'error');
}
});
}

  startFpCooldown(seconds: number): void {
    this.clearFpCooldown();
    this.fpCooldownSeconds = seconds;
    this.updateFpCooldownDisplay();
    this.fpCooldownInterval = setInterval(() => {
      this.fpCooldownSeconds--;
      this.updateFpCooldownDisplay();
      if (this.fpCooldownSeconds <= 0) this.clearFpCooldown();
    }, 1000);
  }

  private updateFpCooldownDisplay(): void {
    const m = Math.floor(this.fpCooldownSeconds / 60);
    const s = this.fpCooldownSeconds % 60;
    this.fpCooldownDisplay = `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
  }

  private clearFpCooldown(): void {
    if (this.fpCooldownInterval) { clearInterval(this.fpCooldownInterval); this.fpCooldownInterval = null; }
    this.fpCooldownSeconds = 0; this.fpCooldownDisplay = '';
  }

  get fpCooldownActive(): boolean { return this.fpCooldownSeconds > 0; }

  onVerifyFpOtp(): void {
    if (this.isLoading) return;
    const otp = this.fpOtpDigits.join('');
    if (!/^\d{6}$/.test(otp)) {this.setMessage('Invalid OTP format.', 'error'); return;}
        this.isLoading = true;
        this.authService.verifyForgotPasswordOtp(this.pendingFpIdentifier, otp).subscribe({
      next: (res: any) => {
        this.isLoading = false;
        this.clearFpOtpTimer();
        this.resetToken = res.resetToken; // ✅ DIRECT JSON ACCESS
        sessionStorage.setItem('reset_token', this.resetToken);
        this.fpOtpDigits = ['', '', '', '', '', ''];
        this.setMessage('OTP verified! Set your new password.', 'success');
        this.switchScreen('RESET_PASSWORD');
},
      error: (err: HttpErrorResponse) => {
        this.isLoading = false;
        if (err.status === 410) {
          this.fpOtpExpired = true; this.clearFpOtpTimer();
          this.setMessage('OTP has expired. Please request a new one.', 'error');
        } else {
          this.setMessage(err.error || 'Invalid OTP. Please try again.', 'error');
        }
      }
    });
  }

  startFpOtpTimer(): void {
    this.clearFpOtpTimer(); this.clearFpCooldown();
    this.fpOtpTimerSeconds = 300; this.fpOtpExpired = false;
    this.updateFpOtpDisplay();
    this.fpOtpTimerInterval = setInterval(() => {
      this.fpOtpTimerSeconds--;
      this.updateFpOtpDisplay();
      if (this.fpOtpTimerSeconds <= 0) { this.clearFpOtpTimer(); this.fpOtpExpired = true; }
    }, 1000);
  }

  private updateFpOtpDisplay(): void {
    const m = Math.floor(this.fpOtpTimerSeconds / 60);
    const s = this.fpOtpTimerSeconds % 60;
    this.fpOtpTimerDisplay = `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
  }

  private clearFpOtpTimer(): void {
    if (this.fpOtpTimerInterval) { clearInterval(this.fpOtpTimerInterval); this.fpOtpTimerInterval = null; }
  }

  get fpOtpTimerActive(): boolean { return this.fpOtpTimerSeconds > 0 && !this.fpOtpExpired; }

  goBackToForgotPassword(): void {
    this.clearFpOtpTimer(); this.clearFpCooldown();
    this.fpOtpDigits = ['', '', '', '', '', ''];
    this.fpOtpExpired = false; this.fpOtpTimerSeconds = 0;
    this.switchScreen('FORGOT_PASSWORD');
  }

  getFpOtpProgress(): number { return (this.fpOtpTimerSeconds / 300) * 100; }

  onResetPassword(): void {
    this.clearMessage();
    if (!this.resetToken) {
        this.setMessage('Session expired. Please verify OTP again.', 'error');
        this.switchScreen('FORGOT_PASSWORD');
      return;
    }
    if (!this.newPassword.trim() || !this.confirmNewPassword.trim()) {
      this.setMessage('Please fill in both password fields.', 'error'); return;
    }
    if (this.newPassword.length < 8) { this.setMessage('Password must be at least 8 characters.', 'error'); return; }
    if (this.newPassword !== this.confirmNewPassword) { this.setMessage('Passwords do not match.', 'error'); return; }
    this.isLoading = true;
    this.authService.resetPassword(this.resetToken, this.newPassword).subscribe({
      next: () => {
        this.isLoading = false;
        this.setMessage('Password reset successfully! Redirecting to login...', 'success');
        this.newPassword = ''; this.confirmNewPassword = ''; 
        this.resetToken = '';
        sessionStorage.removeItem('reset_token');
        setTimeout(() => this.switchScreen('LOGIN'), 2000);
      },
      error: (err: HttpErrorResponse) => {
  this.isLoading = false;

  if (err.status === 401) {
    this.setMessage('Reset session expired. Please request OTP again.', 'error');
    this.switchScreen('FORGOT_PASSWORD');
    return;
  }

  if (err.status === 400) {
    this.setMessage(err.error, 'error'); // SAME_AS_OLD_PASSWORD / WEAK_PASSWORD
    return;
  }

  this.setMessage(err.error || 'Reset failed. Please try again.', 'error');
}
    });
  }

  private focusOtpBox(prefix: string, index: number): void {
    const el = document.getElementById(`${prefix}-${index}`) as HTMLInputElement;
    if (el) { el.focus(); el.select(); }
  }

  private extractTrailingNumber(body: string, fallback: number): number {
    try {
      const lastColon = body.lastIndexOf(':');
      if (lastColon !== -1) {
        const n = parseInt(body.substring(lastColon + 1).trim(), 10);
        if (!isNaN(n) && n > 0 && n <= 300) return n;
      }
    } catch { /* ignore */ }
    return fallback;
  }

  setMessage(msg: string, type: 'success' | 'error' | 'info'): void { this.message = msg; this.messageType = type; }
  clearMessage(): void { this.message = ''; this.messageType = ''; }
  isValidEmail(email: string): boolean { return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email); }
}