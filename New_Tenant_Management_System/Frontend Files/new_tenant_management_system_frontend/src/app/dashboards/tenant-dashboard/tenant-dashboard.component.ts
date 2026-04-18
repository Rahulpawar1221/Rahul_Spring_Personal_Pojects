import { Component, OnInit, OnDestroy } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Router } from '@angular/router';
import { Subscription } from 'rxjs';

const API = 'http://localhost:8080/api';

@Component({
  selector: 'app-tenant-dashboard',
  templateUrl: './tenant-dashboard.component.html',
  styleUrls: ['./tenant-dashboard.component.css']
})
export class TenantDashboardComponent implements OnInit, OnDestroy {

  /* ================= CORE ================= */
  sidebarCollapsed = false;
  currentView = 'dashboard';
  username = '';
  token = '';
  private subs: Subscription[] = [];

  /* ================= UI ================= */
  toastMessage = '';
  toastType: 'success' | 'error' | 'info' = 'info';
  private toastTimer: any;

  /* ================= STATE ================= */
  requestStatus = '';
  isApproved = false;
  tcPending = false;
  canRegister = false;
  canWithdraw = false;
  hasActiveRequest = false;

  trackData: any = null;
  trackLoading = false;

  /* ================= PROFILE ================= */
  profile: any = {};
  profileComplete = false;
  editingProfile = false;
  updatingProfile = false;
  profileLoading = false;

  updateForm: any = {
    full_name: '', phone_number: '', aadhar_number: '',
    pan_number: '', permanent_address: '', permanent_city: '',
    permanent_state: '', permanent_pincode: ''
  };

  /* ================= EMAIL ================= */
  newEmail = '';
  emailOtp = '';
  otpSent = false;
  sendingOtp = false;
  verifyingOtp = false;

  /* ================= REAPPLY ================= */
  showReApplyModal = false;
  reApplyForm: any = {};
  reApplying = false;
  // This holds the array of rejected field names parsed from trackData.rejected_fields
  // It is derived whenever trackData changes — NOT only when modal opens
  rejectedFieldsArray: string[] = [];

  /* ================= T&C ================= */
  tcTerms: any[] = [];
  tcResponses: any = {};
  tcLoading = false;
  tcSubmitting = false;

  /* ================= BILLS ================= */
  bills: any[] = [];
  billsLoading = false;
  pendingBillsCount = 0;
  billFilter: any = { month: '', billStatus: '', paymentStatus: '' };

  showPayModal = false;
  selectedBill: any = null;
  payForm: any = { paymentMethod: '', reference: '' };
  paying = false;

  showBillDetailModal = false;
  billDetail: any = null;

  /* ================= PAYMENTS ================= */
  payments: any[] = [];
  paymentsLoading = false;
  lastPaymentDate = '';

  /* ================= MODALS ================= */
  showVacateModal = false;
  showWithdrawModal = false;
  showEscalateModal = false;
  vacating = false;
  withdrawing = false;
  escalating = false;
  escalationReason = '';

  /* ================= REGISTER FORM ================= */
  registerForm: any = {
    landlord_code: '', full_name: '', phone_number: '',
    aadhar_number: '', pan_number: '',
    permanent_address: '', permanent_city: '',
    permanent_state: '', permanent_pincode: ''
  };
  formErrors: any = {};
  registering = false;
  landlordCodeValid = false;

  /* ================= ALL FIELDS LIST (used in track view + modal) ================= */
  readonly ALL_FIELDS = [
    'full_name',
    'phone_number',
    'aadhar_number',
    'pan_number',
    'permanent_address',
    'permanent_city',
    'permanent_state',
    'permanent_pincode'
  ];

  constructor(private http: HttpClient, private router: Router) {}

  /* ================= LIFECYCLE ================= */
  ngOnInit(): void {
    this.token = localStorage.getItem('tms_token') || '';
    this.username = localStorage.getItem('tms_username') || '';

    if (!this.token) {
      this.router.navigate(['/login']);
      return;
    }

    this.sidebarCollapsed = localStorage.getItem('sidebarCollapsed') === 'true';

    const hash = window.location.hash.replace('#', '');
    if (hash) {
      this.currentView = hash;
      this.handleViewData(hash);
    } else {
      this.refreshDashboard();
    }

    window.addEventListener('popstate', this.onPopState);
  }

  ngOnDestroy(): void {
    this.subs.forEach(s => s.unsubscribe());
    if (this.toastTimer) clearTimeout(this.toastTimer);
    window.removeEventListener('popstate', this.onPopState);
  }

  private onPopState = (event: PopStateEvent) => {
    const view = (event.state?.view) || 'dashboard';
    this.currentView = view;
    this.handleViewData(view);
  };

  /* ================= HELPERS ================= */
  private headers(): HttpHeaders {
    return new HttpHeaders({ Authorization: `Bearer ${this.token}` });
  }

  private sub(obs: any, next: Function, err?: Function) {
    const s = obs.subscribe({
      next: (r: any) => next(r),
      error: (e: any) => err ? err(e) : this.showToast(e?.error || 'Error', 'error')
    });
    this.subs.push(s);
  }

  showToast(msg: string, type: 'success' | 'error' | 'info') {
    this.toastMessage = msg;
    this.toastType = type;
    clearTimeout(this.toastTimer);
    this.toastTimer = setTimeout(() => this.toastMessage = '', 4500);
  }

  formatDate(d: any): string {
    if (!d) return '—';
    try {
      return new Date(d).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
    } catch { return '—'; }
  }

  logout() {
    localStorage.removeItem('tms_token');
    localStorage.removeItem('tms_username');
    localStorage.removeItem('tms_role');
    this.router.navigate(['/login']);
  }

  toggleSidebar() {
    this.sidebarCollapsed = !this.sidebarCollapsed;
    localStorage.setItem('sidebarCollapsed', String(this.sidebarCollapsed));
  }

  /* ================= NAVIGATION ================= */
  navigateTo(view: string) {
    if (this.currentView === view) return;
    window.history.pushState({ view }, '', `/tenant/dashboard`);
    this.currentView = view;
    this.handleViewData(view);
  }

  private handleViewData(view: string) {
    if (view === 'track')    this.loadTrackRequest();
    if (view === 'tc')       this.loadTcTerms();
    if (view === 'bills')    this.searchBills();
    if (view === 'payments') this.loadPaymentHistory();
    if (view === 'profile')  this.loadProfile();
    if (view === 'dashboard') this.refreshDashboard();
  }

  refreshDashboard() { this.loadTrackRequest(true); }

  /* ================= REGISTER ================= */
  validateField(field: string) {
    const value = this.registerForm[field];
    switch (field) {
      case 'landlord_code':
        this.landlordCodeValid = !!value && value.trim().length > 5;
        if (!value?.trim()) this.formErrors[field] = 'Landlord code required';
        else delete this.formErrors[field];
        break;
      case 'full_name':
        if (!value?.trim()) this.formErrors[field] = 'Full name required';
        else delete this.formErrors[field];
        break;
      case 'phone_number':
        if (!/^[6-9][0-9]{9}$/.test(value)) this.formErrors[field] = 'Invalid phone (must start 6-9)';
        else delete this.formErrors[field];
        break;
      case 'aadhar_number':
        if (!/^[0-9]{12}$/.test(value)) this.formErrors[field] = 'Aadhaar must be 12 digits';
        else delete this.formErrors[field];
        break;
      case 'pan_number':
        if (!/^[A-Z]{5}[0-9]{4}[A-Z]{1}$/.test((value || '').toUpperCase())) this.formErrors[field] = 'Invalid PAN (format: ABCDE1234F)';
        else delete this.formErrors[field];
        break;
      case 'permanent_pincode':
        if (!/^[0-9]{6}$/.test(value)) this.formErrors[field] = 'Pincode must be 6 digits';
        else delete this.formErrors[field];
        break;
      default:
        if (!value?.trim()) this.formErrors[field] = 'Required';
        else delete this.formErrors[field];
    }
  }

  clearError(field: string) { delete this.formErrors[field]; }

  isRegisterFormValid(): boolean {
    const f = this.registerForm;
    return !!(
      f.landlord_code?.trim() && f.full_name?.trim() &&
      /^[6-9][0-9]{9}$/.test(f.phone_number) &&
      /^[0-9]{12}$/.test(f.aadhar_number) &&
      /^[A-Z]{5}[0-9]{4}[A-Z]{1}$/.test((f.pan_number || '').toUpperCase()) &&
      f.permanent_address?.trim() && f.permanent_city?.trim() &&
      f.permanent_state?.trim() &&
      /^[0-9]{6}$/.test(f.permanent_pincode) &&
      Object.keys(this.formErrors).length === 0
    );
  }

  resetRegisterForm() {
    this.registerForm = {
      landlord_code: '', full_name: '', phone_number: '', aadhar_number: '',
      pan_number: '', permanent_address: '', permanent_city: '',
      permanent_state: '', permanent_pincode: ''
    };
    this.formErrors = {};
    this.landlordCodeValid = false;
  }

  submitRegisterToLandlord() {
    this.registerForm.pan_number = (this.registerForm.pan_number || '').toUpperCase();
    this.registering = true;
    this.sub(
      this.http.post(`${API}/tenant/register-to-landlord`, this.registerForm, {
        headers: this.headers(), responseType: 'text'
      }),
      (msg: any) => {
        this.showToast(msg || 'Request submitted successfully!', 'success');
        this.registering = false;
        this.resetRegisterForm();
        this.navigateTo('track');
      },
      (err: any) => {
        this.showToast(err?.error || 'Registration failed.', 'error');
        this.registering = false;
      }
    );
  }

  /* ================= TRACK ================= */
  // Backend: GET /api/tenant/track-request
  loadTrackRequest(silent = false) {
  if (!silent) this.trackLoading = true;

  this.sub(
    this.http.get(`${API}/tenant/track-request`, { headers: this.headers() }),
    (d: any) => {
      try {
        this.trackData = d;
        this.requestStatus = d?.request_status || '';

        this.deriveRejectedFields();   // ⚠️ now safe
        this.deriveFlags();
      } catch (err) {
        console.error('TRACK PARSE ERROR:', err);
        this.showToast('Data parsing error', 'error');
      } finally {
        this.trackLoading = false;  // ✅ ALWAYS stops loader
      }
    },
    (e: any) => {
      this.trackLoading = false;
      this.showToast('Failed to load request', 'error');
    }
  );
}

  /**
   * Parses trackData.rejected_fields into rejectedFieldsArray.
   * Called every time trackData is set so the track view and modal
   * both use a single authoritative source.
   */
  private deriveRejectedFields(): void {
  const raw = this.trackData?.rejected_fields;

  // CASE 1: already array (correct backend)
  if (Array.isArray(raw)) {
    this.rejectedFieldsArray = raw
      .map((f: any) => String(f).trim())
      .filter((f: string) => !!f);
    return;
  }

  // CASE 2: string (old format)
  if (typeof raw === 'string' && raw.trim()) {
    this.rejectedFieldsArray = raw
      .split(',')
      .map((f: string) => f.trim())
      .filter((f: string) => !!f);
    return;
  }

  // CASE 3: null / undefined
  this.rejectedFieldsArray = [];
}

  canSubmitRegister = false;
  private deriveFlags() {
    const s = this.requestStatus;
    this.isApproved      = ['APPROVED', 'VACATE_REQUESTED'].includes(s);
    this.tcPending       = ['TERMS_PENDING', 'TERMS_PARTIALLY_ACCEPTED'].includes(s);
    this.canRegister     = true;
     this.canSubmitRegister = ['FREE_TO_APPLY', 'APPLICATION_WITHDRAWN'].includes(s);
    this.canWithdraw     = !!s && !['', 'FREE_TO_APPLY', 'APPLICATION_WITHDRAWN', 'APPROVED', 'VACATE_REQUESTED', 'ESCALATED'].includes(s);
    this.hasActiveRequest = !!s && !['FREE_TO_APPLY', 'APPLICATION_WITHDRAWN'].includes(s);
  }

  /* ================= FIELD STATUS HELPERS ================= */

  /**
   * Returns true if the given field was REJECTED by the landlord.
   * Uses rejectedFieldsArray which is always in sync with trackData.
   */
  isFieldRejected(field: string): boolean {
    return this.rejectedFieldsArray.includes(field);
  }

  /**
   * Returns 'ACCEPTED' or 'REJECTED' label for display in track view.
   */
  getFieldStatus(field: string): string {
    return this.isFieldRejected(field) ? 'REJECTED' : 'ACCEPTED';
  }

  getAllFields(): string[] {
    return this.ALL_FIELDS;
  }

  /* ================= PROGRESS STEPS ================= */
  isStepDone(step: number): boolean {
    const s = this.requestStatus;
    if (step === 0) return !!s && !['FREE_TO_APPLY', 'APPLICATION_WITHDRAWN'].includes(s);
    if (step === 1) return ['ALL_FIELDS_APPROVED', 'TERMS_PENDING', 'TERMS_PARTIALLY_ACCEPTED', 'APPROVED', 'VACATE_REQUESTED', 'ESCALATED'].includes(s);
    if (step === 2) return ['APPROVED', 'VACATE_REQUESTED', 'ESCALATED'].includes(s);
    if (step === 3) return ['APPROVED', 'VACATE_REQUESTED', 'ESCALATED'].includes(s);
    return false;
  }

  isStepActive(step: number): boolean { return step === 0 && this.requestStatus === 'PENDING'; }

  formatFieldName(f: string): string {
    return f.replace(/_/g, ' ').replace(/\b\w/g, c => c.toUpperCase());
  }

  /* ================= T&C ================= */
  loadTcTerms() {
    this.tcLoading = true;
    this.sub(
      this.http.get(`${API}/tenant/track-request`, { headers: this.headers() }),
      (d: any) => {
        this.tcTerms = d?.tc_terms || [];
        this.trackData = d;
        this.deriveRejectedFields();
        this.tcLoading = false;
      },
      () => this.tcLoading = false
    );
  }

  getBillingTerms() { return this.tcTerms.filter((t: any) => t.term_type === 'BILLING'); }
  getTncTerms()     { return this.tcTerms.filter((t: any) => t.term_type === 'TNC'); }
  setTcResponse(num: number, val: boolean) { this.tcResponses[num] = val; }
  getPendingTermsCount() { return this.tcTerms.filter((t: any) => t.term_status === 'PENDING').length; }
  getRespondedCount() { return Object.keys(this.tcResponses).length; }
  allPendingTermsResponded() { return this.getPendingTermsCount() > 0 && this.getPendingTermsCount() === this.getRespondedCount(); }
  getTermStatusClass(s: string) {
    return s === 'ACCEPTED' ? 'term-accepted' : s === 'REJECTED' ? 'term-rejected' : 'term-pending';
  }

  // Backend: PUT /api/tenant/respond-to-tc
  submitTcResponses() {
    this.tcSubmitting = true;
    const responsesArray = Object.entries(this.tcResponses).map(([key, val]) => ({
      term_number: Number(key), accepted: val as boolean
    }));
    this.sub(
      this.http.put(`${API}/tenant/respond-to-tc`,
        { responses: responsesArray },
        { headers: this.headers(), responseType: 'text' }
      ),
      (msg: any) => {
        this.showToast(msg || 'Responses submitted!', 'success');
        this.tcSubmitting = false; this.tcResponses = {};
        this.refreshDashboard(); this.navigateTo('dashboard');
      },
      (err: any) => { this.showToast(err?.error || 'Submission failed.', 'error'); this.tcSubmitting = false; }
    );
  }

  /* ================= BILLS ================= */
  // Backend: POST /api/tenant/search-tenant-bills
  searchBills() {
    this.billsLoading = true;
    this.sub(
      this.http.post(`${API}/tenant/search-tenant-bills`, this.billFilter, { headers: this.headers() }),
      (d: any) => {
        this.bills = d || [];
        this.pendingBillsCount = this.bills.filter((b: any) => b.paymentStatus !== 'SUCCESS').length;
        this.billsLoading = false;
      },
      (err: any) => { this.showToast(err?.error || 'Failed to load bills.', 'error'); this.billsLoading = false; }
    );
  }

  clearBillFilters() { this.billFilter = { month: '', billStatus: '', paymentStatus: '' }; this.searchBills(); }

  openPayBillModal(b: any) { this.selectedBill = b; this.payForm = { paymentMethod: '', reference: '' }; this.showPayModal = true; }
  closePayModal() { this.showPayModal = false; this.selectedBill = null; }

  // Backend: POST /api/tenant/pay-bill
  confirmPayBill() {
    this.paying = true;
    this.sub(
      this.http.post(`${API}/tenant/pay-bill`, {
        billId: this.selectedBill?.billId,
        paymentMethod: this.payForm.paymentMethod,
        reference: this.payForm.reference
      }, { headers: this.headers() }),
      () => {
        this.showToast('Payment successful!', 'success');
        this.paying = false; this.closePayModal(); this.searchBills();
      },
      (err: any) => { this.showToast(err?.error || 'Payment failed.', 'error'); this.paying = false; }
    );
  }

  getBillStatusClass(s: string) {
    const map: any = { SENT: 'chip-sent', PAID: 'chip-paid', OVERDUE: 'chip-overdue', DRAFT: 'chip-pending' };
    return map[s] || 'chip-pending';
  }

  viewBillDetails(bill: any) { this.billDetail = bill; this.showBillDetailModal = true; }

  /* ================= PAYMENTS ================= */
  // Backend: GET /api/tenant/payment-history
  loadPaymentHistory() {
    this.paymentsLoading = true;
    this.sub(
      this.http.get(`${API}/tenant/payment-history`, { headers: this.headers() }),
      (res: any) => {
        this.payments = res || [];
        const latest = this.payments.find((p: any) => p.paymentStatus === 'SUCCESS');
        this.lastPaymentDate = latest ? this.formatDate(latest.paidAt) : '';
        this.paymentsLoading = false;
      },
      () => this.paymentsLoading = false
    );
  }

  getPaymentStatusClass(status: string) { return status === 'SUCCESS' ? 'chip-paid' : 'chip-failed'; }

  /* ================= PROFILE ================= */
  // Backend: GET /api/tenant/view-tenant-profile
  loadProfile() {
    this.profileLoading = true;
    this.sub(
      this.http.get(`${API}/tenant/view-tenant-profile`, { headers: this.headers() }),
      (res: any) => {
        this.profile = res || {};
        this.profileComplete = !!(res?.full_name && res?.phone_number && res?.aadhar_number);
        this.profileLoading = false;
        this.updateForm = {
          full_name: res?.full_name || '', phone_number: res?.phone_number || '',
          aadhar_number: '', pan_number: '',
          permanent_address: res?.permanent_address || '', permanent_city: res?.permanent_city || '',
          permanent_state: res?.permanent_state || '', permanent_pincode: res?.permanent_pincode || ''
        };
      },
      () => this.profileLoading = false
    );
  }

  // Backend: PUT /api/tenant/update-tenant-profile
  submitUpdateProfile() {
    this.updatingProfile = true;
    this.sub(
      this.http.put(`${API}/tenant/update-tenant-profile`, this.updateForm, {
        headers: this.headers(), responseType: 'text'
      }),
      (msg: any) => {
        this.showToast(msg || 'Profile updated!', 'success');
        this.updatingProfile = false; this.editingProfile = false; this.loadProfile();
      },
      (err: any) => { this.showToast(err?.error || 'Update failed.', 'error'); this.updatingProfile = false; }
    );
  }

  // Backend: POST /api/tenant/request-email-update
  requestEmailUpdate() {
    this.sendingOtp = true;
    this.sub(
      this.http.post(`${API}/tenant/request-email-update`, null, {
        headers: this.headers(), params: { newEmail: this.newEmail }, responseType: 'text'
      }),
      (msg: any) => { this.showToast(msg || 'OTP sent!', 'success'); this.otpSent = true; this.sendingOtp = false; },
      (err: any) => { this.showToast(err?.error || 'Failed to send OTP.', 'error'); this.sendingOtp = false; }
    );
  }

  // Backend: POST /api/tenant/verify-email-update-otp
  verifyEmailOtp() {
    this.verifyingOtp = true;
    this.sub(
      this.http.post(`${API}/tenant/verify-email-update-otp`, null, {
        headers: this.headers(), params: { otp: this.emailOtp }, responseType: 'text'
      }),
      (msg: any) => {
        this.showToast(msg || 'Email updated!', 'success');
        this.verifyingOtp = false; this.otpSent = false; this.newEmail = ''; this.emailOtp = '';
        this.loadProfile();
      },
      (err: any) => { this.showToast(err?.error || 'OTP verification failed.', 'error'); this.verifyingOtp = false; }
    );
  }

  maskAadhar(a: string) { return a ? 'XXXX-XXXX-' + a.slice(-4) : '—'; }

  getFullAddress(p: any) {
    if (!p?.permanent_address) return '';
    return [p.permanent_address, p.permanent_city, p.permanent_state, p.permanent_pincode].filter(Boolean).join(', ');
  }

  isSensitiveEditable() {
    return !['APPROVED', 'VACATE_REQUESTED', 'TERMS_PENDING', 'TERMS_PARTIALLY_ACCEPTED', 'ESCALATED'].includes(this.requestStatus);
  }

  /* ================= STATUS / BANNER ================= */
  getStatusClass() {
    if (this.isApproved) return 'status-green';
    if (['PENDING', 'ALL_FIELDS_APPROVED', 'TERMS_PENDING', 'TERMS_PARTIALLY_ACCEPTED'].includes(this.requestStatus)) return 'status-yellow';
    if (this.requestStatus === 'FIELDS_REJECTED') return 'status-yellow';
    return 'status-yellow';
  }

  getStatusLabel() { return this.requestStatus || 'NOT REGISTERED'; }

  getBannerClass() {
    const map: any = {
      APPROVED: 'banner-success',
      PENDING: 'banner-warning',
      FIELDS_REJECTED: 'banner-warning',
      ALL_FIELDS_APPROVED: 'banner-warning',
      TERMS_PENDING: 'banner-warning',
      TERMS_PARTIALLY_ACCEPTED: 'banner-warning',
      VACATE_REQUESTED: 'banner-warning',
      ESCALATED: 'banner-warning'
    };
    return map[this.requestStatus] || 'banner-warning';
  }

  getBannerTitle() {
    const map: any = {
      APPROVED: 'Approved',
      PENDING: 'Under Review',
      FIELDS_REJECTED: 'Fields Rejected — Action Required',
      ALL_FIELDS_APPROVED: 'Fields Approved',
      TERMS_PENDING: 'Terms & Conditions Pending',
      TERMS_PARTIALLY_ACCEPTED: 'Some Terms Rejected',
      VACATE_REQUESTED: 'Vacate Request Raised',
      ESCALATED: 'Escalated to Admin'
    };
    return map[this.requestStatus] || 'Pending Action';
  }

  getBannerDesc() {
    const map: any = {
      APPROVED: 'Your tenancy is active',
      PENDING: 'Your landlord is reviewing your application',
      FIELDS_REJECTED: 'Correct and re-apply to continue',
      ALL_FIELDS_APPROVED: 'Landlord will send T&C shortly',
      TERMS_PENDING: 'Respond to all terms before deadline',
      TERMS_PARTIALLY_ACCEPTED: 'Landlord will revise and resend rejected terms',
      VACATE_REQUESTED: 'Awaiting landlord confirmation',
      ESCALATED: 'Admin will review your case'
    };
    return map[this.requestStatus] || 'Complete pending steps';
  }

  getBannerAction() {
    const map: any = {
      FIELDS_REJECTED: 'track', TERMS_PENDING: 'tc',
      TERMS_PARTIALLY_ACCEPTED: 'tc', PENDING: 'track',
      APPROVED: 'bills', VACATE_REQUESTED: 'track'
    };
    this.navigateTo(map[this.requestStatus] || 'register');
  }

  getBannerActionLabel() {
    const map: any = {
      FIELDS_REJECTED: 'Re-apply',
      TERMS_PENDING: 'Respond Now',
      TERMS_PARTIALLY_ACCEPTED: 'View T&C',
      PENDING: 'Track Status',
      APPROVED: 'View Bills',
      VACATE_REQUESTED: 'Track Request'
    };
    return map[this.requestStatus] || 'OK';
  }

  getStatusPillClass(status: string) {
    const map: any = {
      APPROVED: 'pill-green', PENDING: 'pill-yellow',
      FIELDS_REJECTED: 'pill-yellow', ALL_FIELDS_APPROVED: 'pill-yellow',
      TERMS_PENDING: 'pill-yellow', TERMS_PARTIALLY_ACCEPTED: 'pill-yellow',
      VACATE_REQUESTED: 'pill-yellow', ESCALATED: 'pill-yellow'
    };
    return map[status] || 'pill-yellow';
  }

  /* ================= REAPPLY ================= */

  /**
   * Opens the re-apply modal.
   *
   * FIXED: If trackData already has rejected_fields (e.g. user navigated from track
   * view where data was already loaded), open immediately. Otherwise fetch first.
   * rejectedFieldsArray is always derived from trackData — NOT set here manually.
   */
  openReApplyModal() {
  // Case 1: data already present
  if (
    this.trackData?.request_status === 'FIELDS_REJECTED' &&
    Array.isArray(this.trackData?.rejected_fields) &&
    this.trackData.rejected_fields.length > 0
  ) {
    this.deriveRejectedFields();
    this._openModal();
    return;
  }

  // Case 2: fetch fresh data
  this.trackLoading = true;

  this.http.get(`${API}/tenant/track-request`, { headers: this.headers() }).subscribe({
    next: (d: any) => {
      this.trackData = d;
      this.requestStatus = d?.request_status || '';
      this.deriveRejectedFields();
      this.deriveFlags();
      this.trackLoading = false;

      if (
        !d ||
        d.request_status !== 'FIELDS_REJECTED' ||
        !Array.isArray(d.rejected_fields) ||
        d.rejected_fields.length === 0
      ) {
        this.showToast('No rejected fields to correct right now.', 'info');
        return;
      }

      this._openModal();
    },
    error: () => {
      this.trackLoading = false;
      this.showToast('Failed to load rejection details. Please try again.', 'error');
    }
  });
}

  private _openModal(): void {
    // Reset the form — only pre-fill nothing; tenant must type corrections
    this.reApplyForm = {};
    this.showReApplyModal = true;
  }

  closeReApplyModal() {
    this.showReApplyModal = false;
    this.reApplyForm = {};
  }

  /**
   * Validates per-field rules matching backend validation in tenant_service.reApply()
   * Returns null if valid, error string if invalid.
   */
  private validateReApplyField(field: string, value: string): string | null {
    if (!value || value.trim() === '') {
      return `${this.formatFieldName(field)} is required.`;
    }
    switch (field) {
      case 'phone_number':
        if (!/^[6-9][0-9]{9}$/.test(value.trim()))
          return 'Phone Number must be 10 digits starting with 6-9.';
        break;
      case 'aadhar_number':
        if (!/^\d{12}$/.test(value.trim()))
          return 'Aadhaar Number must be exactly 12 digits.';
        break;
      case 'pan_number':
        if (!/^[A-Z]{5}[0-9]{4}[A-Z]$/.test(value.trim().toUpperCase()))
          return 'PAN must be in format ABCDE1234F.';
        break;
      case 'permanent_pincode':
        if (!/^[0-9]{6}$/.test(value.trim()))
          return 'Pincode must be exactly 6 digits.';
        break;
    }
    return null;
  }

  /**
   * Backend: PUT /api/tenant/re-apply
   * Sends ONLY the rejected fields with corrected values.
   * Validates each field before sending.
   */
  submitReApply() {
    if (!this.rejectedFieldsArray.length) {
      this.showToast('No rejected fields found.', 'error');
      return;
    }

    // Validate all rejected fields
    for (const field of this.rejectedFieldsArray) {
      const val = this.reApplyForm[field];
      const err = this.validateReApplyField(field, val || '');
      if (err) {
        this.showToast(err, 'error');
        return;
      }
    }

    // Uppercase PAN if present
    if (this.reApplyForm['pan_number']) {
      this.reApplyForm['pan_number'] = this.reApplyForm['pan_number'].toUpperCase().trim();
    }

    // Build payload — only send rejected fields, trim all values
    const payload: any = {};
    for (const field of this.rejectedFieldsArray) {
      payload[field] = (this.reApplyForm[field] || '').trim();
    }

    this.reApplying = true;

    // Backend expects PUT /api/tenant/re-apply with body matching tenant_request_dto
    this.http.put(`${API}/tenant/re-apply`, payload, {
      headers: this.headers(),
      responseType: 'text'
    }).subscribe({
      next: (res: any) => {
        this.showToast(res || 'Re-application submitted successfully!', 'success');
        this.reApplying = false;
        this.closeReApplyModal();
        // Refresh so UI reflects new PENDING status
        this.loadTrackRequest();
      },
      error: (err: any) => {
        this.showToast(err?.error || 'Re-apply failed. Please try again.', 'error');
        this.reApplying = false;
      }
    });
  }

  /* ================= VACATE ================= */
  openVacateModal()  { this.showVacateModal = true; }
  closeVacateModal() { this.showVacateModal = false; }

  // Backend: PUT /api/tenant/raise-vacate-request
  confirmVacateRequest() {
    this.vacating = true;
    this.sub(
      this.http.put(`${API}/tenant/raise-vacate-request`, {}, { headers: this.headers(), responseType: 'text' }),
      (msg: any) => {
        this.showToast(msg || 'Vacate request raised!', 'success');
        this.vacating = false; this.closeVacateModal(); this.refreshDashboard();
      },
      (err: any) => { this.showToast(err?.error || 'Failed.', 'error'); this.vacating = false; }
    );
  }

  // Backend: PUT /api/tenant/withdraw-vacate-request
  withdrawVacateRequest() {
    this.sub(
      this.http.put(`${API}/tenant/withdraw-vacate-request`, {}, { headers: this.headers(), responseType: 'text' }),
      (msg: any) => { this.showToast(msg || 'Vacate request withdrawn!', 'success'); this.refreshDashboard(); },
      (err: any) => { this.showToast(err?.error || 'Failed.', 'error'); }
    );
  }

  /* ================= WITHDRAW APPLICATION ================= */
  openWithdrawModal()  { this.showWithdrawModal = true; }
  closeWithdrawModal() { this.showWithdrawModal = false; }

  // Backend: PUT /api/tenant/withdraw-application
  confirmWithdraw() {
    this.withdrawing = true;
    this.sub(
      this.http.put(`${API}/tenant/withdraw-application`, {}, { headers: this.headers(), responseType: 'text' }),
      (msg: any) => {
        this.showToast(msg || 'Application withdrawn!', 'success');
        this.withdrawing = false; this.closeWithdrawModal(); this.refreshDashboard();
      },
      (err: any) => { this.showToast(err?.error || 'Withdrawal failed.', 'error'); this.withdrawing = false; }
    );
  }

  /* ================= ESCALATE ================= */
  openEscalateModal() { this.showEscalateModal = true; }

  // Backend: POST /api/tenant/escalate-to-admin  — @RequestParam reason
  submitEscalation() {
    this.escalating = true;
    this.sub(
      this.http.post(`${API}/tenant/escalate-to-admin`, null, {
        headers: this.headers(), params: { reason: this.escalationReason }, responseType: 'text'
      }),
      (msg: any) => {
        this.showToast(msg || 'Escalation submitted!', 'success');
        this.escalating = false; this.showEscalateModal = false;
        this.escalationReason = ''; this.refreshDashboard();
      },
      (err: any) => { this.showToast(err?.error || 'Escalation failed.', 'error'); this.escalating = false; }
    );
  }
}