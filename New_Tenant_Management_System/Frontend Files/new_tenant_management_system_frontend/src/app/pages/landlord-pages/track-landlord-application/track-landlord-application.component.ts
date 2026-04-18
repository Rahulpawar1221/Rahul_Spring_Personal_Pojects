import { Component } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';

// ── FIX 1: removed trailing slash that caused double-slash in URL ──
const BASE_URL = 'http://localhost:8080/api/landlord';

const FIELD_DEFS: { key: string; label: string }[] = [
  { key: 'full_name',        label: 'Full Name'        },
  { key: 'phone_number',     label: 'Phone Number'     },
  { key: 'aadhar_number',    label: 'Aadhaar Number'   },
  { key: 'pan_number',       label: 'PAN Number'       },
  { key: 'property_address', label: 'Property Address' },
  { key: 'city',             label: 'City'             },
  { key: 'state',            label: 'State'            },
  { key: 'pincode',          label: 'Pincode'          },
  { key: 'property_type',    label: 'Property Type'    },
];

// ── FIX 2: per-field validation rules ──
const FIELD_VALIDATORS: Record<string, { pattern: RegExp; message: string }> = {
  aadhar_number: { pattern: /^\d{12}$/,                   message: 'Aadhaar must be exactly 12 digits.'                              },
  pan_number:    { pattern: /^[A-Z]{5}[0-9]{4}[A-Z]$/,   message: 'PAN must be exactly 10 characters in format ABCDE1234F.'        },
  phone_number:  { pattern: /^\d{10}$/,                   message: 'Phone number must be exactly 10 digits.'                        },
  pincode:       { pattern: /^\d{6}$/,                    message: 'Pincode must be exactly 6 digits.'                              },
  full_name:     { pattern: /^[a-zA-Z\s]{2,}$/,           message: 'Full name must contain only letters, at least 2 characters.'   },
};

export interface LandlordTrackDto {
  username: string;
  full_name: string;
  phone_number: string;
  aadhar_number?: string;
  pan_number?: string;
  property_address?: string;
  city?: string;
  state?: string;
  pincode?: string;
  property_type?: string;
  approval_status: 'PENDING' | 'APPROVED' | 'REJECTED' | 'ESCALATED';
  rejected_reason?: string;
  rejected_fields?: string[];
  approved_at?: string;
  rejected_at?: string;
  reapply_deadline?: string;

  // ✅ NEW FIELD STATUS
  field_status?: Record<string, 'PENDING' | 'ACCEPTED' | 'NEEDS_CORRECTION'>;
}

@Component({
  selector: 'app-track-landlord-application',
  // standalone: true,
  // imports: [CommonModule, FormsModule],
  templateUrl: './track-landlord-application.component.html',
  styleUrls: ['./track-landlord-application.component.css'],
})
export class TrackLandlordApplicationComponent {

  step: 'email' | 'detail' = 'email';

  lookupInput = '';
  lookupLoading = false;
  lookupError = '';

  application: LandlordTrackDto | null = null;
  allFields = FIELD_DEFS;

  // Re-apply
  showReApplyScreen = false;
  reApplyForm: Record<string, string> = {};
  reApplyFieldErrors: Record<string, string> = {};   // ← per-field error messages
  reApplyLoading = false;
  reApplyError = '';
  reApplySuccess = '';

  // Escalate
  showEscalatePanel = false;
  escalateReason = '';
  escalateLoading = false;
  escalateMsg = '';
  escalateMsgType: 'success' | 'error' = 'success';

  // Withdraw
  showWithdrawConfirm = false;
  withdrawLoading = false;
  withdrawMsg = '';
  withdrawMsgType: 'success' | 'error' = 'success';

  actionMsg = '';
  actionMsgType: 'success' | 'error' = 'success';

  constructor(private http: HttpClient, private router: Router) {}

  getFieldStatus(key: string): 'PENDING' | 'ACCEPTED' | 'NEEDS_CORRECTION' {
    return this.application?.field_status?.[key] || 'PENDING';
  }

  isPendingField(key: string): boolean {
    return this.getFieldStatus(key) === 'PENDING';
  }

  isAcceptedField(key: string): boolean {
    return this.getFieldStatus(key) === 'ACCEPTED';
  }


  goToLogin() {
    this.router.navigate(['/login']);
  }

  // ─────────────────────────────────────────────────────────
  // LOOKUP
  // ─────────────────────────────────────────────────────────
  lookup() {
    const input = this.lookupInput.trim();
    if (!input) return;

    this.lookupLoading = true;
    this.lookupError = '';

    this.http
      .get<LandlordTrackDto>(`${BASE_URL}/track-application`, {
        params: { usernameOrEmail: input },
      })
      .subscribe({
        next: (data) => {
          this.application = data;
          this.step = 'detail';
          this.lookupLoading = false;
        },
        error: () => {
          this.lookupLoading = false;
          this.lookupError = 'Application not found';
        },
      });
  }

  refresh() {
    if (!this.lookupInput.trim()) return;
    this.lookup();
  }

  reset() {
    this.step = 'email';
    this.application = null;
    this.lookupError = '';
    this.closeAll();
  }

  // ─────────────────────────────────────────────────────────
  // FIELD HELPERS
  // ─────────────────────────────────────────────────────────
  isRejectedField(key: string): boolean {
    if (!this.application?.rejected_fields?.length) return false;
    if (this.application.approval_status !== 'REJECTED') return false;
    return this.application.rejected_fields.includes(key);
  }

  getFieldValue(key: string): string {
    return (this.application as any)?.[key] ?? '—';
  }

  get rejectedFieldDefs(): { key: string; label: string }[] {
    if (!this.application?.field_status) return [];

    return FIELD_DEFS.filter(
      (f) => this.application!.field_status![f.key] === 'NEEDS_CORRECTION'
    );
  }

  // ─────────────────────────────────────────────────────────
  // STATUS DISPLAY
  // ─────────────────────────────────────────────────────────
  statusHeroClass(): string {
    switch (this.application?.approval_status) {
      case 'APPROVED':  return 'status-hero status-hero--approved';
      case 'REJECTED':  return 'status-hero status-hero--rejected';
      case 'ESCALATED': return 'status-hero status-hero--escalated';
      default:          return 'status-hero status-hero--pending';
    }
  }

  statusBadgeClass(): string {
    switch (this.application?.approval_status) {
      case 'APPROVED':  return 'status-hero-badge status-hero--approved';
      case 'REJECTED':  return 'status-hero-badge status-hero--rejected';
      case 'ESCALATED': return 'status-hero-badge status-hero--escalated';
      default:          return 'status-hero-badge status-hero--pending';
    }
  }

  statusLabel(): string {
    switch (this.application?.approval_status) {
      case 'APPROVED':  return 'Application Approved!';
      case 'REJECTED':  return 'Application Rejected';
      case 'ESCALATED': return 'Escalated to Super Admin';
      default:          return 'Under Review';
    }
  }

  statusDescription(): string {
    switch (this.application?.approval_status) {
      case 'APPROVED':  return 'Congratulations! Your landlord application has been approved. You can now log in to the platform.';
      case 'REJECTED':  return 'Your application was rejected by the admin. Please review the flagged fields below and re-apply with corrections.';
      case 'ESCALATED': return 'Your application has been escalated to the Super Admin for priority review. You will be notified via email.';
      default:          return 'Your application is currently being reviewed by an admin. This usually takes up to 5 business days.';
    }
  }

  formatDate(dateStr: string | undefined): string {
    if (!dateStr) return '—';
    try {
      return new Date(dateStr).toLocaleDateString('en-IN', {
        day: '2-digit', month: 'short', year: 'numeric',
        hour: '2-digit', minute: '2-digit'
      });
    } catch { return dateStr; }
  }

  // ─────────────────────────────────────────────────────────
  // RE-APPLY — with per-field validation
  // ─────────────────────────────────────────────────────────
  openReApply() {
    this.reApplyForm = {};
    this.reApplyFieldErrors = {};
    this.reApplyError = '';
    this.reApplySuccess = '';
    this.showReApplyScreen = true;
    this.showEscalatePanel = false;
    this.showWithdrawConfirm = false;
  }

  closeReApply() {
    this.showReApplyScreen = false;
    this.reApplyForm = {};
    this.reApplyFieldErrors = {};
    this.reApplyError = '';
    this.reApplySuccess = '';
  }

  // Validate a single field — returns error string or empty string
  validateField(key: string): string {
    const value = (this.reApplyForm[key] || '').trim();
    if (!value) return 'This field is required.';
    const rule = FIELD_VALIDATORS[key];
    if (rule && !rule.pattern.test(value)) return rule.message;
    return '';
  }

  // Called on (ngModelChange) — live validation as user types
  onFieldChange(key: string) {
    this.reApplyFieldErrors[key] = this.validateField(key);
  }

  // Aadhaar: only digits, max 12
onAadharInput(event: any) {
  let value = event.target.value;

  value = value.replace(/\D/g, ''); // remove non-digits
  if (value.length > 12) value = value.slice(0, 12);

  event.target.value = value;
  this.reApplyForm['aadhar_number'] = value;

  this.onFieldChange('aadhar_number');
}

// PAN: ABCDE1234F format
onPanChange(value: string) {
  if (!value) {
    this.reApplyForm['pan_number'] = '';
    return;
  }

  value = value.toUpperCase().replace(/[^A-Z0-9]/g, '');

  let formatted = '';

  for (let i = 0; i < value.length; i++) {
    const char = value[i];

    if (i < 5 && /[A-Z]/.test(char)) {
      formatted += char;
    } else if (i >= 5 && i < 9 && /[0-9]/.test(char)) {
      formatted += char;
    } else if (i === 9 && /[A-Z]/.test(char)) {
      formatted += char;
    }
  }

  this.reApplyForm['pan_number'] = formatted;

  this.onFieldChange('pan_number');
}

  isReApplyFormValid(): boolean {
    return this.rejectedFieldDefs.every(f => {
      const value = (this.reApplyForm[f.key] || '').trim();
      if (!value) return false;                          // empty → invalid
      if (this.reApplyFieldErrors[f.key]) return false;  // has error → invalid
      return true;
    });
  }

  submitReApply() {
    // Validate all fields before submitting
    this.reApplyFieldErrors = {};
    let hasError = false;
    for (const f of this.rejectedFieldDefs) {
      const err = this.validateField(f.key);
      if (err) { this.reApplyFieldErrors[f.key] = err; hasError = true; }
    }
    if (hasError) {
      this.reApplyError = 'Please fix the highlighted errors before re-applying.';
      return;
    }

    this.reApplyLoading = true;
    this.reApplyError = '';
    this.reApplySuccess = '';

    const payload: Record<string, string> = {};
    this.rejectedFieldDefs.forEach(f => { payload[f.key] = this.reApplyForm[f.key].trim(); });

    this.http.put(`${BASE_URL}/re-apply`, payload, {
      params: { username: this.application!.username },
      responseType: 'text'
    }).subscribe({
      next: (msg) => {
        this.reApplyLoading = false;
        this.reApplySuccess = msg || 'Re-application submitted successfully! Your application is under review again.';
        setTimeout(() => { this.closeReApply(); this.refresh(); }, 2200);
      },
      error: (err) => {
        this.reApplyLoading = false;
        this.reApplyError = err.error || 'Failed to submit re-application. Please try again.';
      }
    });
  }

  // ─────────────────────────────────────────────────────────
  // ESCALATE
  // ─────────────────────────────────────────────────────────
  openEscalate() {
    this.escalateReason = '';
    this.escalateMsg = '';
    this.showEscalatePanel = true;
    this.showReApplyScreen = false;
    this.showWithdrawConfirm = false;
  }

  closeEscalate() {
    this.showEscalatePanel = false;
    this.escalateReason = '';
    this.escalateMsg = '';
  }

  submitEscalate() {
    const reason = this.escalateReason.trim();
    if (!reason) return;
    this.escalateLoading = true;
    this.escalateMsg = '';

    this.http.post(`${BASE_URL}/escalate-to-super-admin`, null, {
      params: { username: this.application!.username, reason },
      responseType: 'text'
    }).subscribe({
      next: (msg) => {
        this.escalateLoading = false;
        this.escalateMsgType = 'success';
        this.escalateMsg = msg || 'Escalation submitted. Super Admin has been notified.';
        this.closeEscalate();
        this.actionMsg = this.escalateMsg;
        this.actionMsgType = 'success';
        setTimeout(() => this.refresh(), 1500);
      },
      error: (err) => {
        this.escalateLoading = false;
        this.escalateMsgType = 'error';
        this.escalateMsg = err.error || 'Failed to escalate. Please try again later.';
      }
    });
  }

  // ─────────────────────────────────────────────────────────
  // WITHDRAW
  // ─────────────────────────────────────────────────────────
  confirmWithdraw() {
    this.withdrawLoading = true;
    this.withdrawMsg = '';

    this.http.delete(`${BASE_URL}/withdraw-application`, {
      params: { username: this.application!.username },
      responseType: 'text'
    }).subscribe({
      next: (msg) => {
        this.withdrawLoading = false;
        this.withdrawMsgType = 'success';
        this.withdrawMsg = msg || 'Application withdrawn successfully.';
        this.showWithdrawConfirm = false;
        setTimeout(() => this.reset(), 2500);
      },
      error: (err) => {
        this.withdrawLoading = false;
        this.withdrawMsgType = 'error';
        this.withdrawMsg = err.error || 'Failed to withdraw application. Please try again.';
      }
    });
  }

  // ─────────────────────────────────────────────────────────
  // UTILITY
  // ─────────────────────────────────────────────────────────
  // Returns contextual placeholder hint per field
  fieldPlaceholder(key: string): string {
    switch (key) {
      case 'aadhar_number': return '12-digit Aadhaar number';
      case 'pan_number':    return 'e.g. ABCDE1234F';
      case 'phone_number':  return '10-digit mobile number';
      case 'pincode':       return '6-digit pincode';
      default:              return 'Enter ' + (FIELD_DEFS.find(f => f.key === key)?.label ?? key);
    }
  }

  closeAll() {
    this.showReApplyScreen = false;
    this.showEscalatePanel = false;
    this.showWithdrawConfirm = false;
    this.reApplyForm = {};
    this.reApplyFieldErrors = {};
    this.reApplyError = '';
    this.reApplySuccess = '';
    this.escalateReason = '';
    this.escalateMsg = '';
    this.withdrawMsg = '';
    this.actionMsg = '';
  }
}