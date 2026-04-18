import { Component, OnDestroy, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { HttpClient, HttpHeaders, HttpErrorResponse } from '@angular/common/http';

// ── 4 screens in the landlord registration flow ─────────────────────
type LandlordRegScreen =
  | 'SEND_OTP'               // Screen 1: Enter email → send OTP
  | 'VERIFY_OTP'             // Screen 2: Enter 6-digit OTP
  | 'COMPLETE_REGISTRATION'  // Screen 3: Choose username + password
  | 'SUBMIT_DETAILS';        // Screen 4: Personal + property details

// Property type options for the dropdown
const PROPERTY_TYPES = [
  'Apartment',
  'Independent House',
  'Villa',
  'Studio',
  'PG / Hostel',
  'Commercial Space',
  'Shop',
  'Warehouse',
  'Other'
];

// Indian states for dropdown
const INDIAN_STATES = [
  'Andhra Pradesh', 'Arunachal Pradesh', 'Assam', 'Bihar', 'Chhattisgarh',
  'Goa', 'Gujarat', 'Haryana', 'Himachal Pradesh', 'Jharkhand', 'Karnataka',
  'Kerala', 'Madhya Pradesh', 'Maharashtra', 'Manipur', 'Meghalaya', 'Mizoram',
  'Nagaland', 'Odisha', 'Punjab', 'Rajasthan', 'Sikkim', 'Tamil Nadu',
  'Telangana', 'Tripura', 'Uttar Pradesh', 'Uttarakhand', 'West Bengal',
  'Delhi', 'Jammu & Kashmir', 'Ladakh', 'Puducherry', 'Chandigarh', 'Other'
];

@Component({
  selector: 'app-register-as-landlord',
  templateUrl: './register-as-landlord.component.html',
  styleUrls: ['./register-as-landlord.component.css']
})
export class RegisterAsLandlordComponent implements OnInit, OnDestroy {

  currentScreen: LandlordRegScreen = 'SEND_OTP';
  animating = false;

  // ── Screen 1: Send OTP ───────────────────────────────────────────
  sendOtpEmail    = '';
  sendOtpLoading  = false;

  // ── Screen 2: Verify OTP ─────────────────────────────────────────
  otpDigits:     string[] = ['', '', '', '', '', ''];
  otpTimerSeconds = 180;   // 3 minutes — matches backend OTP expiry
  otpTimerDisplay = '03:00';
  otpExpired      = false;
  resendLoading   = false;
  resendLimitReached = false;
  private otpTimerInterval: any;

  // ── Screen 3: Complete Registration ──────────────────────────────
  regUsername          = '';
  regPassword          = '';
  regConfirmPassword   = '';
  showRegPassword      = false;
  showRegConfirmPassword = false;
  regLoading           = false;

  // ── Screen 4: Submit Details ──────────────────────────────────────
  // Personal
  fullName     = '';
  phoneNumber  = '';
  aadharNumber = '';
  panNumber    = '';
  // Property
  propertyAddress = '';
  city            = '';
  state           = '';
  pincode         = '';
  propertyType    = '';

  readonly propertyTypes  = PROPERTY_TYPES;
  readonly indianStates   = INDIAN_STATES;
  detailsLoading = false;

  // ── Shared state ─────────────────────────────────────────────────
  isLoading    = false;
  message      = '';
  messageType: 'success' | 'error' | 'info' | '' = '';

  // Persisted across screens / page refresh
  pendingEmail = '';

  // localStorage keys
  private readonly TOKEN_KEY = 'landlord_registration_token';
  private readonly EMAIL_KEY = 'landlord_registration_email';
  private readonly STEP3_TOKEN_KEY = 'landlord_submit_details_token';

  private readonly BASE = 'http://localhost:8080/api/landlord';

  constructor(
    private http:   HttpClient,
    private router: Router
  ) {}

  ngOnInit(): void {
    // ── Restore session from localStorage on page refresh / return ──
    const savedToken  = localStorage.getItem(this.TOKEN_KEY);
    const savedEmail  = localStorage.getItem(this.EMAIL_KEY);
    const step3Token  = localStorage.getItem(this.STEP3_TOKEN_KEY);

    if (step3Token && savedEmail) {
      // User completed step 3 — they have the submit-details token
      this.pendingEmail = savedEmail;
      this.switchScreen('SUBMIT_DETAILS');
      return;
    }

    if (savedToken && savedEmail) {
      // User verified OTP — they have the registration token
      this.pendingEmail = savedEmail;
      this.switchScreen('COMPLETE_REGISTRATION');
      return;
    }

    // Fresh start
    this.currentScreen = 'SEND_OTP';
  }

  ngOnDestroy(): void {
    this.clearOtpTimer();
  }

  // ── Auth header helper ─────────────────────────────────────────
  private bearerHeader(token: string): HttpHeaders {
  return new HttpHeaders({
    Authorization: `Bearer ${token}`,
    'Content-Type': 'application/json'   // 🔥 ADD THIS
  });
}

  // ── Screen navigation with card animation ─────────────────────
  switchScreen(screen: LandlordRegScreen): void {
    this.animating = true;
    this.clearMessage();

    if (screen === 'SEND_OTP') {
      // Going back to start — clear all stored state
      this.clearLocalStorage();
      this.clearOtpTimer();
    }

    setTimeout(() => {
      this.currentScreen = screen;
      this.animating = false;
    }, 300);
  }

  private clearLocalStorage(): void {
    localStorage.removeItem(this.TOKEN_KEY);
    localStorage.removeItem(this.EMAIL_KEY);
    localStorage.removeItem(this.STEP3_TOKEN_KEY);
  }

  // ══════════════════════════════════════════════════════════════════
  //  SCREEN 1 — SEND OTP
  //  POST /api/landlord/send-otp?email=
  //  201 → OTP_SENT (new user)
  //  200 → OTP_RESENT (resend)
  //  202 → OTP_ALREADY_SENT (still valid)
  //  409 → already registered → redirect to login
  //  429 → resend limit reached
  // ══════════════════════════════════════════════════════════════════

  onSendOtp(): void {
    this.clearMessage();
    if (!this.sendOtpEmail.trim() || !this.isValidEmail(this.sendOtpEmail)) {
      this.setMessage('Please enter a valid email address.', 'error'); return;
    }

    this.sendOtpLoading = true;
    const email = this.sendOtpEmail.trim().toLowerCase();

    this.http.post(`${this.BASE}/send-otp`, null, {
      params: { email },
      observe: 'response',
      responseType: 'text'
    }).subscribe({
      next: (response: any) => {
        this.sendOtpLoading = false;
        const status: number = response.status;
        const body: string = (response.body ?? '').toString();

        this.pendingEmail = email;

        if (status === 202) {
          // OTP already sent and still valid — show info, go to verify
          this.setMessage('An OTP was already sent and is still valid. Please check your inbox.', 'info');
          this.otpDigits = ['', '', '', '', '', ''];
          this.resendLimitReached = false;
          this.startOtpTimer(180);
          setTimeout(() => {
            this.switchScreen('VERIFY_OTP');
            setTimeout(() => this.focusBox('otp', 0), 350);
          }, 1500);
          return;
        }

        // 201 OTP_SENT or 200 OTP_RESENT
        this.otpDigits = ['', '', '', '', '', ''];
        this.resendLimitReached = false;
        this.startOtpTimer(180);
        setTimeout(() => {
          this.switchScreen('VERIFY_OTP');
          setTimeout(() => this.focusBox('otp', 0), 350);
        }, 800);
      },
      error: (err: HttpErrorResponse) => {
        this.sendOtpLoading = false;
        if (err.status === 409) {
          // Already registered
          this.setMessage('This email is already registered. Please login instead.', 'info');
          setTimeout(() => this.router.navigate(['/login']), 2500);
        } else if (err.status === 429) {
          this.resendLimitReached = true;
          this.setMessage('OTP resend limit reached (max 3). Please try again later.', 'error');
        } else {
          this.setMessage(err.error || 'Failed to send OTP. Please try again.', 'error');
        }
      }
    });
  }

  // ══════════════════════════════════════════════════════════════════
  //  SCREEN 2 — VERIFY OTP
  //  POST /api/landlord/verify-otp?email=&otp=
  //  200 → "OTP_VERIFIED:<registration_token>"
  //  410 → expired, 401 → invalid
  // ══════════════════════════════════════════════════════════════════

  onVerifyOtp(): void {
    const otp = this.otpDigits.join('');
    if (!/^\d{6}$/.test(otp)) {
      this.setMessage('Please enter the complete 6-digit OTP.', 'error'); return;
    }

    this.isLoading = true;
    this.clearMessage();

    this.http.post(`${this.BASE}/verify-otp`, null, {
      params: { email: this.pendingEmail, otp },
      responseType: 'text'
    }).subscribe({
      next: (res: string) => {
        this.isLoading = false;
        this.clearOtpTimer();

        // Extract registration token from "OTP_VERIFIED:<token>"
        const tokenMatch = res.match(/OTP_VERIFIED:(.+)$/);
        if (tokenMatch) {
          const regToken = tokenMatch[1].trim();
          localStorage.setItem(this.TOKEN_KEY, regToken);
          localStorage.setItem(this.EMAIL_KEY, this.pendingEmail);
        }

        this.setMessage('Email verified! Set your credentials.', 'success');
        setTimeout(() => this.switchScreen('COMPLETE_REGISTRATION'), 1200);
      },
      error: (err: HttpErrorResponse) => {
        this.isLoading = false;
        if (err.status === 410) {
          this.otpExpired = true;
          this.clearOtpTimer();
          this.setMessage('OTP has expired. Please resend.', 'error');
        } else if (err.status === 401) {
          this.setMessage('Incorrect OTP. Please try again.', 'error');
        } else {
          this.setMessage(err.error || 'Verification failed. Please try again.', 'error');
        }
      }
    });
  }

  onResendOtp(): void {
    if (!this.otpExpired || this.resendLoading || this.resendLimitReached) return;
    this.resendLoading = true;
    this.clearMessage();

    this.http.post(`${this.BASE}/send-otp`, null, {
      params: { email: this.pendingEmail },
      observe: 'response',
      responseType: 'text'
    }).subscribe({
      next: (response: any) => {
        this.resendLoading = false;
        if (response.status === 429) {
          this.resendLimitReached = true;
          this.setMessage('OTP resend limit reached. Please try again later.', 'error');
          return;
        }
        // Clear OTP boxes
        this.otpDigits = ['', '', '', '', '', ''];
        for (let i = 0; i < 6; i++) {
          const el = document.getElementById(`otp-${i}`) as HTMLInputElement;
          if (el) { el.value = ''; el.classList.remove('filled'); }
        }
        this.setMessage('OTP resent to your email.', 'info');
        this.startOtpTimer(180);
        setTimeout(() => this.focusBox('otp', 0), 100);
      },
      error: (err: HttpErrorResponse) => {
        this.resendLoading = false;
        if (err.status === 429) {
          this.resendLimitReached = true;
          this.setMessage('OTP resend limit reached. Please try again later.', 'error');
        } else {
          this.setMessage(err.error || 'Failed to resend OTP.', 'error');
        }
      }
    });
  }

  // OTP Timer (3 min = 180s, matches backend expiry)
  startOtpTimer(initialSeconds = 180): void {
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

  // ══════════════════════════════════════════════════════════════════
  //  SCREEN 3 — COMPLETE REGISTRATION
  //  POST /api/landlord/complete-registration
  //  Body: { username, password }
  //  Header: Authorization: Bearer <registration_token>
  //  200 → "SUBMIT_DETAILS_TOKEN:<token>"
  //  409 → username taken, 401 → invalid/expired token
  // ══════════════════════════════════════════════════════════════════

  get regValid(): boolean {
    return this.regUsername.trim().length >= 3 &&
           this.regPassword.length >= 6 &&
           this.regPassword === this.regConfirmPassword;
  }

  onCompleteRegistration(): void {
    this.clearMessage();

    const regToken = localStorage.getItem(this.TOKEN_KEY);
    if (!regToken) {
      this.setMessage('Session expired. Please verify your email again.', 'error');
      this.clearLocalStorage();
      setTimeout(() => this.switchScreen('SEND_OTP'), 1800);
      return;
    }

    if (!this.regUsername.trim() || this.regUsername.trim().length < 3) {
      this.setMessage('Username must be at least 3 characters.', 'error'); return;
    }
    if (this.regPassword.length < 6) {
      this.setMessage('Password must be at least 6 characters.', 'error'); return;
    }
    if (this.regPassword !== this.regConfirmPassword) {
      this.setMessage('Passwords do not match.', 'error'); return;
    }

    this.regLoading = true;

    this.http.post(`${this.BASE}/complete-registration`,
      { username: this.regUsername.trim(), password: this.regPassword },
      { headers: this.bearerHeader(regToken), responseType: 'text' }
    ).subscribe({
      next: (res: string) => {
        this.regLoading = false;

        // Extract submit-details token from "SUBMIT_DETAILS_TOKEN:<token>"
        const match = res.match(/SUBMIT_DETAILS_TOKEN:(.+)$/);
        if (match) {
          const submitToken = match[1].trim();
          // Swap tokens — registration token is no longer needed
          localStorage.removeItem(this.TOKEN_KEY);
          localStorage.setItem(this.STEP3_TOKEN_KEY, submitToken);
          localStorage.setItem(this.EMAIL_KEY, this.pendingEmail);
        }

        this.setMessage('Credentials saved! Now fill in your details.', 'success');
        setTimeout(() => this.switchScreen('SUBMIT_DETAILS'), 1200);
      },
      error: (err: HttpErrorResponse) => {
        this.regLoading = false;
        if (err.status === 409) {
          this.setMessage('This username is already taken. Please choose another.', 'error');
        } else if (err.status === 401) {
          this.setMessage('Session expired. Please verify your email again.', 'error');
          this.clearLocalStorage();
          setTimeout(() => this.switchScreen('SEND_OTP'), 2000);
        } else {
          this.setMessage(err.error || 'Registration failed. Please try again.', 'error');
        }
      }
    });
  }

  // ══════════════════════════════════════════════════════════════════
  //  SCREEN 4 — SUBMIT DETAILS
  //  POST /api/landlord/submit-details
  //  Body: { full_name, phone_number, aadhar_number, pan_number,
  //          property_address, city, state, pincode, property_type }
  //  Header: Authorization: Bearer <submit_details_token>
  //  201 → LANDLORD_REGISTERED_SUCCESSFULLY
  //  401 → invalid/expired token, 403 → incomplete registration
  // ══════════════════════════════════════════════════════════════════

  get detailsValid(): boolean {
    return !!(
      this.fullName.trim() &&
      this.phoneNumber.trim() &&
      this.aadharNumber.trim() &&
      this.panNumber.trim() &&
      this.propertyAddress.trim() &&
      this.city.trim() &&
      this.state.trim() &&
      this.pincode.trim() &&
      this.propertyType
    );
  }

  onSubmitDetails(): void {
    this.clearMessage();

    const submitToken = localStorage.getItem(this.STEP3_TOKEN_KEY);
    if (!submitToken) {
      this.setMessage('Session expired. Please start the registration again.', 'error');
      this.clearLocalStorage();
      setTimeout(() => this.switchScreen('SEND_OTP'), 1800);
      return;
    }

    // Validate all fields
    if (!this.fullName.trim()) { this.setMessage('Full name is required.', 'error'); return; }
    if (!this.validatePhone(this.phoneNumber)) { this.setMessage('Please enter a valid 10-digit phone number.', 'error'); return; }
    if (!this.validateAadhar(this.aadharNumber)) { this.setMessage('Aadhaar number must be 12 digits.', 'error'); return; }
    if (!this.validatePan(this.panNumber)) { this.setMessage('PAN must be in format ABCDE1234F.', 'error'); return; }
    if (!this.propertyAddress.trim()) { this.setMessage('Property address is required.', 'error'); return; }
    if (!this.city.trim()) { this.setMessage('City is required.', 'error'); return; }
    if (!this.state) { this.setMessage('Please select your state.', 'error'); return; }
    if (!this.validatePincode(this.pincode)) { this.setMessage('Pincode must be exactly 6 digits.', 'error'); return; }
    if (!this.propertyType) { this.setMessage('Please select a property type.', 'error'); return; }

    this.detailsLoading = true;

    const body = {
  full_name: this.fullName.trim(),
  phone_number: this.phoneNumber.trim(),
  aadhar_number: this.aadharNumber.trim(),
  pan_number: this.panNumber.trim(),
  property_address: this.propertyAddress.trim(),
  city: this.city.trim(),
  state: this.state,
  pincode: this.pincode.trim(),
  property_type: this.propertyType
};

    this.http.post(`${this.BASE}/submit-details`, body,
      { headers: this.bearerHeader(submitToken), responseType: 'text' }
    ).subscribe({
      next: () => {
        this.detailsLoading = false;
        // Clear all stored registration state — flow complete
        this.clearLocalStorage();
        this.setMessage(
          'Registration complete! Your application is under review. You will be notified via email.',
          'success'
        );
        // Do NOT redirect to login — landlord must wait for admin approval
        // Show success screen instead
        setTimeout(() => this.switchScreen('SUBMIT_DETAILS'), 0); // stays on success view
        this.currentScreen = 'SUBMIT_DETAILS'; // keep screen, show success state
        this.detailsSubmitted = true;
      },
      error: (err: HttpErrorResponse) => {
        this.detailsLoading = false;
        if (err.status === 401) {
          this.setMessage('Session expired. Please start again.', 'error');
          this.clearLocalStorage();
          setTimeout(() => this.switchScreen('SEND_OTP'), 2000);
        } else if (err.status === 409) {
          this.setMessage('Details already submitted. Please use Track Application to check your status.', 'info');
          setTimeout(() => this.router.navigate(['/landlord/track-application']), 2500);
        } else {
          this.setMessage(err.error || 'Submission failed. Please try again.', 'error');
        }
      }
    });
  }

  // Tracks whether submission was successful (to show success state on screen 4)
  detailsSubmitted = false;

  // ══════════════════════════════════════════════════════════════════
  //  OTP INPUT HANDLING (reused from tenant component — same pattern)
  // ══════════════════════════════════════════════════════════════════

  onOtpInput(event: Event, index: number, digits: string[], prefix: string): void {
    const input = event.target as HTMLInputElement;
    const raw   = input.value.replace(/\D/g, '');
    const char  = raw.length > 0 ? raw[raw.length - 1] : '';
    digits[index] = char;
    input.value   = char;
    if (char) input.classList.add('filled'); else input.classList.remove('filled');
    if (char && index < 5) {
      setTimeout(() => {
        const next = document.getElementById(`${prefix}-${index + 1}`) as HTMLInputElement;
        if (next) { next.focus(); next.select(); }
      }, 0);
    }
  }

  onOtpKeydown(event: KeyboardEvent, index: number, prefix: string): void {
    const digits = this.otpDigits;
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
    if (event.key === 'ArrowLeft'  && index > 0) (document.getElementById(`${prefix}-${index - 1}`) as HTMLInputElement)?.focus();
    if (event.key === 'ArrowRight' && index < 5) (document.getElementById(`${prefix}-${index + 1}`) as HTMLInputElement)?.focus();
  }

  onOtpPaste(event: ClipboardEvent, prefix: string): void {
    event.preventDefault();
    const pasted = event.clipboardData?.getData('text').replace(/\D/g, '').slice(0, 6) || '';
    this.otpDigits.fill('');
    for (let i = 0; i < 6; i++) {
      const el = document.getElementById(`${prefix}-${i}`) as HTMLInputElement;
      if (el) { el.value = ''; el.classList.remove('filled'); }
    }
    pasted.split('').forEach((ch, i) => {
      if (i < 6) {
        this.otpDigits[i] = ch;
        const el = document.getElementById(`${prefix}-${i}`) as HTMLInputElement;
        if (el) { el.value = ch; el.classList.add('filled'); }
      }
    });
    const idx = Math.min(pasted.length, 5);
    setTimeout(() => (document.getElementById(`${prefix}-${idx}`) as HTMLInputElement)?.focus(), 0);
  }

  onOtpFocus(event: FocusEvent): void {
    (event.target as HTMLInputElement).select();
  }

  // ── Validators ────────────────────────────────────────────────
  isValidEmail(email: string): boolean { return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email); }
  validatePhone(p: string): boolean    { return /^\d{10}$/.test(p.trim()); }
  validateAadhar(a: string): boolean   { return /^\d{12}$/.test(a.trim().replace(/\s/g, '')); }
  validatePan(p: string): boolean      { return /^[A-Z]{5}[0-9]{4}[A-Z]$/i.test(p.trim()); }
  validatePincode(p: string): boolean  { return /^\d{6}$/.test(p.trim()); }

  private focusBox(prefix: string, index: number): void {
    const el = document.getElementById(`${prefix}-${index}`) as HTMLInputElement;
    if (el) { el.focus(); el.select(); }
  }

  setMessage(msg: string, type: 'success' | 'error' | 'info'): void { this.message = msg; this.messageType = type; }
  clearMessage(): void { this.message = ''; this.messageType = ''; }

  goToLogin(): void            { this.router.navigate(['/login']); }
  goToTrackApp(): void         { this.router.navigate(['/landlord/track-application']); }
  goToLandlordServices(): void { this.router.navigate(['/landlord-services']); }
}