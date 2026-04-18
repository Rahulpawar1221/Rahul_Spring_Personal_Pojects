import { Component, OnInit, OnDestroy } from '@angular/core';
import { Router, ActivatedRoute } from '@angular/router';
import { HttpClient, HttpHeaders, HttpParams, HttpErrorResponse } from '@angular/common/http';
import { Subscription } from 'rxjs';
import { AuthService } from '../../services/auth.service';

export type AdminView =
  | 'overview'
  | 'pending-landlords'
  | 'approved-landlords'
  | 'rejected-landlords'
  | 'tenant-escalations';

export interface LandlordResponseDto {
  username: string;
  full_name: string;
  email: string;
  phone_number: string;
  aadhar_number: string;
  pan_number: string;
  property_address: string;
  city: string;
  state: string;
  pincode: string;
  property_type: string;
  landlord_code: string | null;
  approval_status: string;
  created_at: string;
  approved_at: string | null;
  approved_by: string | null;
  rejected_at: string | null;
  rejected_by: string | null;
  rejected_reason: string | null;
  rejected_fields: string[] | null;
  escalation_reason: string | null;
  escalated_at: string | null;
}

export interface AdminEscalationDto {
  tenant_username: string;
  tenant_full_name: string;
  tenant_email: string;
  tenant_phone_number: string;
  tenant_permanent_address: string;
  tenant_permanent_city: string;
  tenant_permanent_state: string;
  tenant_permanent_pincode: string;
  landlord_code: string;
  landlord_name: string;
  landlord_email: string;
  landlord_phone_number: string;
  landlord_property_address: string;
  landlord_city: string;
  landlord_state: string;
  vacate_requested_at: string;
  escalated_at: string;
  days_since_vacate_request: number;
  days_since_escalation: number;
  escalation_reason: string;
}

const REJECTABLE_FIELDS = [
  'full_name','phone_number','aadhar_number','pan_number',
  'property_address','city','state','pincode','property_type'
];

@Component({
  selector: 'app-admin-dashboard',
  templateUrl: './admin-dashboard.component.html',
  styleUrls: ['./admin-dashboard.component.css']
})
export class AdminDashboardComponent implements OnInit, OnDestroy {

  currentView: AdminView = 'overview';
  username = '';
  sidebarOpen = false;

  private BASE = 'http://localhost:8080/api/admin';
  private routeSub!: Subscription;

  // ── Landlord lists ────────────────────────────────────────────────
  pendingLandlords:  LandlordResponseDto[] = [];
  approvedLandlords: LandlordResponseDto[] = [];
  rejectedLandlords: LandlordResponseDto[] = [];

  pendingLoading  = false;
  approvedLoading = false;
  rejectedLoading = false;

  pendingError  = '';
  approvedError = '';
  rejectedError = '';

  // ── Selected landlord ─────────────────────────────────────────────
  selectedLandlord: LandlordResponseDto | null = null;

  // ── Approve ───────────────────────────────────────────────────────
  showApproveModal  = false;
  approveLoading    = false;
  approveMsg        = '';
  approveMsgType: 'success'|'error'|'' = '';

  // ── Reject ────────────────────────────────────────────────────────
  showRejectPanel   = false;
  rejectReason      = '';
  rejectFields:     string[] = [];
  rejectLoading     = false;
  rejectMsg         = '';
  rejectMsgType: 'success'|'error'|'' = '';
  readonly rejectableFields = REJECTABLE_FIELDS;

  // ── Tenant escalations ────────────────────────────────────────────
  tenantEscalations:  AdminEscalationDto[] = [];
  escalationsLoading  = false;
  escalationsError    = '';
  selectedEscalation: AdminEscalationDto | null = null;

  showDetachModal  = false;
  detachLoading    = false;
  detachMsg        = '';
  detachMsgType: 'success'|'error'|'' = '';

  // ── Overview counts ───────────────────────────────────────────────
  countsLoading = true;
  private countsDone = 0;

  constructor(
    private router:      Router,
    private route:       ActivatedRoute,
    private http:        HttpClient,
    private authService: AuthService
  ) {}

  ngOnInit(): void {
    this.username = this.authService.getUsername() || 'Admin';

    this.routeSub = this.route.queryParams.subscribe(params => {
      const view = (params['view'] as AdminView) || 'overview';
      this.currentView = view;
      this.sidebarOpen = false;
      this.closeAllPanels();

      switch (this.currentView) {
        case 'overview':           this.loadAllCounts();    break;
        case 'pending-landlords':  this.loadPending();      break;
        case 'approved-landlords': this.loadApproved();     break;
        case 'rejected-landlords': this.loadRejected();     break;
        case 'tenant-escalations': this.loadEscalations();  break;
      }
    });
  }

  ngOnDestroy(): void { this.routeSub?.unsubscribe(); }

  private get headers(): HttpHeaders {
    return new HttpHeaders({ Authorization: `Bearer ${this.authService.getToken()}` });
  }

  navigateTo(view: AdminView): void {
    this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { view },
      queryParamsHandling: 'merge'
    });
  }

  isActive(view: AdminView): boolean { return this.currentView === view; }
  logout(): void { this.authService.clearSession(); this.router.navigate(['/login']); }
  toggleSidebar(): void { this.sidebarOpen = !this.sidebarOpen; }

  private closeAllPanels(): void {
    this.selectedLandlord   = null;
    this.selectedEscalation = null;
    this.showApproveModal   = false;
    this.showRejectPanel    = false;
    this.showDetachModal    = false;
    this.approveMsg = ''; this.rejectMsg = ''; this.detachMsg = '';
    this.rejectReason = ''; this.rejectFields = [];
  }

  // ══════════════════════════════════════════════════════════════════
  //  OVERVIEW COUNTS
  // ══════════════════════════════════════════════════════════════════
  loadAllCounts(): void {
    this.countsLoading = true; this.countsDone = 0;
    const done = () => { this.countsDone++; if (this.countsDone >= 4) this.countsLoading = false; };

    this.http.get<LandlordResponseDto[]>(`${this.BASE}/pending-landlords`, { headers: this.headers })
      .subscribe({ next: d => { this.pendingLandlords = d; done(); }, error: () => { this.pendingLandlords = []; done(); } });
    this.http.get<LandlordResponseDto[]>(`${this.BASE}/approved-landlords`, { headers: this.headers })
      .subscribe({ next: d => { this.approvedLandlords = d; done(); }, error: () => { this.approvedLandlords = []; done(); } });
    this.http.get<LandlordResponseDto[]>(`${this.BASE}/rejected-landlords`, { headers: this.headers })
      .subscribe({ next: d => { this.rejectedLandlords = d; done(); }, error: () => { this.rejectedLandlords = []; done(); } });
    this.http.get<AdminEscalationDto[]>(`${this.BASE}/escalated-tenants`, { headers: this.headers })
      .subscribe({ next: d => { this.tenantEscalations = d; done(); }, error: () => { this.tenantEscalations = []; done(); } });
  }

  get pendingCount():    number { return this.pendingLandlords.length; }
  get approvedCount():   number { return this.approvedLandlords.length; }
  get rejectedCount():   number { return this.rejectedLandlords.length; }
  get escalationCount(): number { return this.tenantEscalations.length; }

  // ══════════════════════════════════════════════════════════════════
  //  LANDLORD LISTS
  // ══════════════════════════════════════════════════════════════════
  loadPending(): void {
    this.pendingLoading = true; this.pendingError = '';
    this.http.get<LandlordResponseDto[]>(`${this.BASE}/pending-landlords`, { headers: this.headers })
      .subscribe({
        next: d => { this.pendingLoading = false; this.pendingLandlords = d; },
        error: (err: HttpErrorResponse) => { this.pendingLoading = false; this.pendingLandlords = []; if (err.status !== 404) this.pendingError = err.error || 'Failed to load.'; }
      });
  }

  loadApproved(): void {
    this.approvedLoading = true; this.approvedError = '';
    this.http.get<LandlordResponseDto[]>(`${this.BASE}/approved-landlords`, { headers: this.headers })
      .subscribe({
        next: d => { this.approvedLoading = false; this.approvedLandlords = d; },
        error: (err: HttpErrorResponse) => { this.approvedLoading = false; this.approvedLandlords = []; if (err.status !== 404) this.approvedError = err.error || 'Failed to load.'; }
      });
  }

  loadRejected(): void {
    this.rejectedLoading = true; this.rejectedError = '';
    this.http.get<LandlordResponseDto[]>(`${this.BASE}/rejected-landlords`, { headers: this.headers })
      .subscribe({
        next: d => { this.rejectedLoading = false; this.rejectedLandlords = d; },
        error: (err: HttpErrorResponse) => { this.rejectedLoading = false; this.rejectedLandlords = []; if (err.status !== 404) this.rejectedError = err.error || 'Failed to load.'; }
      });
  }

  selectLandlord(l: LandlordResponseDto): void {
    this.selectedLandlord = l;
    this.showApproveModal = false;
    this.showRejectPanel  = false;
    this.approveMsg = ''; this.rejectMsg = '';
    this.rejectReason = ''; this.rejectFields = [];
  }

  closeDetail(): void {
    this.selectedLandlord = null;
    this.showApproveModal = false;
    this.showRejectPanel  = false;
  }

  // ══════════════════════════════════════════════════════════════════
  //  APPROVE
  // ══════════════════════════════════════════════════════════════════
  confirmApprove(): void {
    if (!this.selectedLandlord) return;
    const params = new HttpParams().set('username', this.selectedLandlord.username);
    this.approveLoading = true; this.approveMsg = '';
    this.http.put(`${this.BASE}/approve-landlord`, null, { headers: this.headers, params, responseType: 'text' })
      .subscribe({
        next: msg => {
          this.approveLoading = false; this.approveMsg = msg; this.approveMsgType = 'success';
          this.showApproveModal = false;
          setTimeout(() => {
            this.pendingLandlords = this.pendingLandlords.filter(l => l.username !== this.selectedLandlord?.username);
            this.closeDetail();
          }, 2000);
        },
        error: (err: HttpErrorResponse) => {
          this.approveLoading = false; this.approveMsg = err.error || 'Approval failed.'; this.approveMsgType = 'error';
        }
      });
  }

  // ══════════════════════════════════════════════════════════════════
  //  REJECT
  // ══════════════════════════════════════════════════════════════════
  toggleRejectField(f: string): void {
    const i = this.rejectFields.indexOf(f);
    if (i === -1) this.rejectFields.push(f); else this.rejectFields.splice(i, 1);
  }

  isFieldSelected(f: string): boolean { return this.rejectFields.includes(f); }

  fieldLabel(f: string): string { return f.replace(/_/g, ' ').replace(/\b\w/g, c => c.toUpperCase()); }

  confirmReject(): void {
    if (!this.selectedLandlord) return;
    this.rejectMsg = '';
    if (!this.rejectReason.trim()) { this.rejectMsg = 'Please provide a rejection reason.'; this.rejectMsgType = 'error'; return; }
    if (!this.rejectFields.length) { this.rejectMsg = 'Please select at least one rejected field.'; this.rejectMsgType = 'error'; return; }

    const params = new HttpParams().set('username', this.selectedLandlord.username);
    this.rejectLoading = true;
    this.http.put(`${this.BASE}/reject-landlord`, { rejected_reason: this.rejectReason.trim(), rejected_fields: this.rejectFields },
      { headers: this.headers, params, responseType: 'text' }
    ).subscribe({
      next: msg => {
        this.rejectLoading = false; this.rejectMsg = msg; this.rejectMsgType = 'success';
        setTimeout(() => {
          this.pendingLandlords = this.pendingLandlords.filter(l => l.username !== this.selectedLandlord?.username);
          this.closeDetail();
        }, 2000);
      },
      error: (err: HttpErrorResponse) => {
        this.rejectLoading = false; this.rejectMsg = err.error || 'Rejection failed.'; this.rejectMsgType = 'error';
      }
    });
  }

  // ══════════════════════════════════════════════════════════════════
  //  TENANT ESCALATIONS
  // ══════════════════════════════════════════════════════════════════
  loadEscalations(): void {
    this.escalationsLoading = true; this.escalationsError = '';
    this.http.get<AdminEscalationDto[]>(`${this.BASE}/escalated-tenants`, { headers: this.headers })
      .subscribe({
        next: d => { this.escalationsLoading = false; this.tenantEscalations = d; },
        error: (err: HttpErrorResponse) => {
          this.escalationsLoading = false; this.tenantEscalations = [];
          if (err.status !== 404) this.escalationsError = err.error || 'Failed to load.';
        }
      });
  }

  selectEscalation(e: AdminEscalationDto): void {
    this.selectedEscalation = e;
    this.showDetachModal = false; this.detachMsg = ''; this.detachMsgType = '';
  }

  closeEscalationDetail(): void { this.selectedEscalation = null; this.showDetachModal = false; }

  confirmDetach(): void {
    if (!this.selectedEscalation) return;
    const params = new HttpParams().set('tenantUsername', this.selectedEscalation.tenant_username);
    this.detachLoading = true; this.detachMsg = '';
    this.http.put(`${this.BASE}/detach-tenant`, null, { headers: this.headers, params, responseType: 'text' })
      .subscribe({
        next: msg => {
          this.detachLoading = false; this.detachMsg = msg; this.detachMsgType = 'success';
          this.showDetachModal = false;
          setTimeout(() => {
            this.tenantEscalations = this.tenantEscalations.filter(e => e.tenant_username !== this.selectedEscalation?.tenant_username);
            this.closeEscalationDetail();
          }, 2000);
        },
        error: (err: HttpErrorResponse) => {
          this.detachLoading = false; this.detachMsg = err.error || 'Detach failed.'; this.detachMsgType = 'error';
        }
      });
  }

  // ── Helpers ───────────────────────────────────────────────────────
  formatDate(d: string | null): string {
    if (!d) return '—';
    return new Date(d).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
  }

  urgencyClass(days: number): string {
    if (days >= 7) return 'urgency--high';
    if (days >= 3) return 'urgency--med';
    return 'urgency--low';
  }

  avatarInitial(name: string | null, fallback: string): string {
    return (name || fallback).charAt(0).toUpperCase();
  }
}