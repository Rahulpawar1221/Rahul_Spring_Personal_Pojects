import { Component, OnInit, OnDestroy, ViewEncapsulation } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Router } from '@angular/router';
import { Subscription } from 'rxjs';

const API = 'http://localhost:8080/api';

@Component({
  selector: 'app-landlord-dashboard',
  templateUrl: './landlord-dashboard.component.html',
  styleUrls: ['./landlord-dashboard.component.css'],
  encapsulation: ViewEncapsulation.None
})
export class LandlordDashboardComponent implements OnInit, OnDestroy {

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

  /* ================= TENANTS ================= */
  pendingTenants: any[] = [];
  approvedTenants: any[] = [];
  vacateTenants: any[] = [];
  pendingLoading = false;
  approvedLoading = false;
  vacateLoading = false;

  

  /* ================= REVIEW TENANT FIELDS ================= */
  showReviewModal = false;
  selectedTenant: any = null;
  reviewFields: string[] = [];
  reviewing = false;
  allFieldsList = [
    'full_name', 'phone_number', 'aadhar_number', 'pan_number',
    'permanent_address', 'permanent_city', 'permanent_state', 'permanent_pincode'
  ];

  /* ================= PROPOSAL / T&C ================= */
  showProposalModal = false;
  proposalTenantUsername = '';
  proposalItems: any[] = [];
  sendingProposal = false;
  termTypes = ['TNC', 'BILLING'];
  billingKeys = ['RENT', 'DEPOSIT', 'MAINTENANCE', 'ELECTRICITY'];

  /* ================= TC STATUS ================= */
  showTcStatusModal = false;
  tcStatusTenantUsername = '';
  tcStatusItems: any[] = [];
  tcStatusLoading = false;

  /* ================= RESEND TC ================= */
  showResendTcModal = false;
  resendTcTenantUsername = '';
  correctedTerms: any[] = [];
  newTerms: any[] = [];
  resendingTc = false;

  /* ================= BILLING ================= */
  showActivateBillingModal = false;
  activateBillingTenantId: number | null = null;
  activateBillingForm: any = {
    tenant_id: null,
    tenant_type: '',
    start_date: null,
    initial_meter_reading: null
  };
  activatingBilling = false;

  showGenerateBillModal = false;
  generateBillTenantId: number | null = null;
  generateBillTenantName = '';
  currentReading: number | null = null;
  generatingBill = false;

  /* ================= BILL SEARCH ================= */
  billFilter: any = { month: '', billStatus: '', paymentStatus: '', tenantId: null };
  bills: any[] = [];
  billsLoading = false;

  /* ================= TENANTS WITHOUT BILLS ================= */
  tenantsWithoutBills: any = null;
  twbMonth = '';
  twbLoading = false;

  /* ================= VACATE CONFIRM ================= */
  showConfirmVacateModal = false;
  vacateConfirmUsername = '';
  confirmingVacate = false;

  /* ================= TERMINATE ================= */
  showTerminateModal = false;
  terminateUsername = '';
  terminating = false;

  /* ================= REJECT APPLICATION ================= */
  showRejectAppModal = false;
  rejectAppUsername = '';
  rejectAppFields: string[] = [];
  rejectingApp = false;

  /* ================= UPDATE TENANT DETAILS ================= */
  showUpdateTenantModal = false;
  updateTenantUsername = '';
  updateTenantForm: any = {
    current_address: '',
    lease_start_date: null,
    lease_end_date: null,
    monthly_rent: null
  };
  updatingTenant = false;

  /* ================= DASHBOARD STATS ================= */
  dashboardStats: any = {
    pending: 0,
    approved: 0,
    vacate: 0,
    billsPending: 0
  };

  constructor(private http: HttpClient, private router: Router) {}

  /* ================= LIFECYCLE ================= */
  ngOnInit(): void {
    this.token = localStorage.getItem('tms_token') || '';
    this.username = localStorage.getItem('tms_username') || '';

    if (!this.token) {
      this.router.navigate(['/login']);
      return;
    }

    this.sidebarCollapsed = localStorage.getItem('sidebarCollapsed_landlord') === 'true';

    const hash = window.location.hash.replace('#', '');
    this.currentView = hash || 'dashboard'; 
    this.handleViewData(this.currentView);
    window.addEventListener('popstate', this.onPopState);
  }

  ngOnDestroy(): void { 
    this.subs.forEach(s => s.unsubscribe()); 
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
      error: (e: any) => err ? err(e) : this.showToast(e?.error || 'Something went wrong.', 'error')
    });
    this.subs.push(s);
  }

  showToast(msg: string, type: 'success' | 'error' | 'info') {
    this.toastMessage = msg;
    this.toastType = type;
    clearTimeout(this.toastTimer);
    this.toastTimer = setTimeout(() => this.toastMessage = '', 4000);
  }

  formatDate(d: any): string {
    if (!d) return '—';
    try { return new Date(d).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' }); }
    catch { return '—'; }
  }

  formatFieldName(f: string): string {
    return f.replace(/_/g, ' ').replace(/\b\w/g, c => c.toUpperCase());
  }

  logout() {
    localStorage.removeItem('tms_token');
    localStorage.removeItem('tms_username');
    localStorage.removeItem('tms_role');
    localStorage.clear();
    this.router.navigate(['/login']);
  }

  toggleSidebar() {
    this.sidebarCollapsed = !this.sidebarCollapsed;
    localStorage.setItem('sidebarCollapsed_landlord', String(this.sidebarCollapsed));
  }

  navigateTo(view: string) {
    if (this.currentView === view) return;
    window.history.pushState({ view }, '', `/landlord/dashboard`);
    this.currentView = view;
    this.handleViewData(view);
  }

  private handleViewData(view: string) {
    if (view === 'pending')   this.loadPendingTenants();
    if (view === 'approved')  this.loadApprovedTenants();
    if (view === 'vacate')    this.loadVacateTenants();
    if (view === 'bills')     this.searchBills();
    if (view === 'dashboard') this.refreshDashboard();
  }

  refreshDashboard() {
    this.loadPendingTenants(true);
    this.loadApprovedTenants(true);
    this.loadVacateTenants(true);
  }

  /* ================= TENANTS ================= */
  // GET /api/landlord/pending-tenants
  loadPendingTenants(silent = false) {
  if (!silent) this.pendingLoading = true;

  this.http.get(`${API}/landlord/pending-tenants`, {
    headers: this.headers()
  }).subscribe({

    next: (res: any) => {
      const tenants = res || [];

      // 🔥 Sort by priority (important UX fix)
      const statusPriority: any = {
        PENDING: 1,
        FIELDS_REJECTED: 2,
        TERMS_PENDING: 3,
        TERMS_PARTIALLY_ACCEPTED: 4
      };

      this.pendingTenants = tenants.sort((a: any, b: any) => {
        return (statusPriority[a.request_status] || 99) -
               (statusPriority[b.request_status] || 99);
      });

      // ✅ count ALL pending-like tenants
      this.dashboardStats.pending = this.pendingTenants.length;

      this.pendingLoading = false;
    },

    error: (err) => {
      console.error('Pending API Error:', err);

      if (err.status === 404) {
        this.pendingTenants = [];
        this.dashboardStats.pending = 0;

      } else if (err.status === 401) {
        this.showToast('Session expired. Please login again.', 'error');
        this.logout();

      } else {
        this.showToast('Failed to load pending tenants', 'error');
      }

      this.pendingLoading = false;
    }
  });
}

  // GET /api/landlord/approved-tenants
  loadApprovedTenants(silent = false) { if (!silent) this.approvedLoading = true; this.http.get(`${API}/landlord/approved-tenants`, { headers: this.headers() }) .subscribe({ next: (res: any) => { this.approvedTenants = res || []; this.dashboardStats.approved = this.approvedTenants.length; this.approvedLoading = false; }, error: (err) => { console.error('Approved API Error:', err); if (err.status === 404) { this.approvedTenants = []; this.dashboardStats.approved = 0; } else if (err.status === 401) { this.logout(); } else { this.showToast('Failed to load approved tenants', 'error'); } this.approvedLoading = false; } }); }

  // GET /api/landlord/vacate-requested-tenants
  loadVacateTenants(silent = false) { if (!silent) this.vacateLoading = true; this.http.get(`${API}/landlord/vacate-requested-tenants`, { headers: this.headers() }) .subscribe({ next: (res: any) => { this.vacateTenants = res || []; this.dashboardStats.vacate = this.vacateTenants.length; this.vacateLoading = false; }, error: (err) => { console.error('Vacate API Error:', err); if (err.status === 404) { this.vacateTenants = []; this.dashboardStats.vacate = 0; } else { this.showToast('Failed to load vacate requests', 'error'); } this.vacateLoading = false; } }); }

  /* ================= REVIEW TENANT FIELDS ================= */
  openReviewModal(tenant: any) {
    this.selectedTenant = tenant;
    this.reviewFields = [];
    this.showReviewModal = true;
  }

  toggleReviewField(field: string) {
    const idx = this.reviewFields.indexOf(field);
    if (idx === -1) this.reviewFields.push(field);
    else this.reviewFields.splice(idx, 1);
  }

  isFieldSelected(field: string) {
    return this.reviewFields.includes(field);
  }

  // PUT /api/landlord/review-tenant-fields?tenantUsername=X
  // Body: { rejected_fields: [...] }
  submitReview(approve: boolean) {
    this.reviewing = true;
    const body = approve ? { rejected_fields: [] } : { rejected_fields: this.reviewFields };
    this.sub(
      this.http.put(`${API}/landlord/review-tenant-fields?tenantUsername=${this.selectedTenant.username}`,
        body, { headers: this.headers(), responseType: 'text' }),
      (msg: any) => {
        this.showToast(msg || (approve ? 'Fields approved!' : 'Fields rejected!'), 'success');
        this.reviewing = false;
        this.showReviewModal = false;
        this.loadPendingTenants();
      },
      (err: any) => { this.showToast(err?.error || 'Failed.', 'error'); this.reviewing = false; }
    );
  }

  /* ================= SEND PROPOSAL ================= */
  openProposalModal(tenantUsername: string) {
    this.proposalTenantUsername = tenantUsername;
    this.proposalItems = [
      { term_text: 'RENT', term_type: 'BILLING', value: null },
      { term_text: 'ELECTRICITY', term_type: 'BILLING', value: null },
      { term_text: '', term_type: 'TNC', value: null }
    ];
    this.showProposalModal = true;
  }

  addProposalItem() {
    this.proposalItems.push({ term_text: '', term_type: 'TNC', value: null });
  }

  removeProposalItem(i: number) {
    this.proposalItems.splice(i, 1);
  }

  isBillingType(item: any) { return item.term_type === 'BILLING'; }

  // PUT /api/landlord/send-proposal?tenantUsername=X
  // Body: { items: [...] }
  submitProposal() {
    this.sendingProposal = true;
    const items = this.proposalItems.filter(i => i.term_text?.trim());
    this.sub(
      this.http.put(`${API}/landlord/send-proposal?tenantUsername=${this.proposalTenantUsername}`,
        { items }, { headers: this.headers(), responseType: 'text' }),
      (msg: any) => {
        this.showToast(msg || 'Proposal sent successfully!', 'success');
        this.sendingProposal = false;
        this.showProposalModal = false;
        this.loadApprovedTenants();
        this.loadPendingTenants();
      },
      (err: any) => { this.showToast(err?.error || 'Failed to send proposal.', 'error'); this.sendingProposal = false; }
    );
  }

  /* ================= TC STATUS ================= */
  openTcStatus(tenantUsername: string) {
    this.tcStatusTenantUsername = tenantUsername;
    this.tcStatusItems = [];
    this.tcStatusLoading = true;
    this.showTcStatusModal = true;
    // GET /api/landlord/tenant-tc-status?tenantUsername=X
    this.sub(
      this.http.get(`${API}/landlord/tenant-tc-status?tenantUsername=${tenantUsername}`, { headers: this.headers() }),
      (d: any) => { this.tcStatusItems = d || []; this.tcStatusLoading = false; },
      (e: any) => { this.showToast(e?.error || 'Failed to load T&C status.', 'error'); this.tcStatusLoading = false; }
    );
  }

  getTermStatusClass(s: string) {
    return s === 'ACCEPTED' ? 'term-accepted' : s === 'REJECTED' ? 'term-rejected' : 'term-pending';
  }

  getBillingTcItems() { return this.tcStatusItems.filter((t: any) => t.term_type === 'BILLING'); }
  getTncTcItems()     { return this.tcStatusItems.filter((t: any) => t.term_type === 'TNC'); }

  /* ================= RESEND TC ================= */
  openResendTcModal(tenantUsername: string) {
    this.resendTcTenantUsername = tenantUsername;
    this.correctedTerms = [];
    this.newTerms = [];
    this.showResendTcModal = true;
    // Load current rejected terms
    this.sub(
      this.http.get(`${API}/landlord/tenant-tc-status?tenantUsername=${tenantUsername}`, { headers: this.headers() }),
      (d: any) => {
        const rejected = (d || []).filter((t: any) => t.term_status === 'REJECTED');
        this.correctedTerms = rejected.map((t: any) => ({
          term_number: t.term_number,
          term_text: t.term_text,
          term_type: t.term_type,
          value: t.term_value
        }));
      }
    );
  }

  addNewTerm() {
    this.newTerms.push({ term_text: '', term_type: 'TNC', value: null });
  }

  removeNewTerm(i: number) { this.newTerms.splice(i, 1); }

  // PUT /api/landlord/resend-tc?tenantUsername=X
  submitResendTc() {
    this.resendingTc = true;
    const body = {
      corrected_terms: this.correctedTerms,
      new_terms: this.newTerms.filter(t => t.term_text?.trim())
    };
    this.sub(
      this.http.put(`${API}/landlord/resend-tc?tenantUsername=${this.resendTcTenantUsername}`,
        body, { headers: this.headers(), responseType: 'text' }),
      (msg: any) => {
        this.showToast(msg || 'Terms resent successfully!', 'success');
        this.resendingTc = false;
        this.showResendTcModal = false;
        this.loadApprovedTenants();
        this.loadPendingTenants();
      },
      (err: any) => { this.showToast(err?.error || 'Failed to resend T&C.', 'error'); this.resendingTc = false; }
    );
  }

  /* ================= REJECT APPLICATION ================= */
  openRejectAppModal(tenantUsername: string) {
    this.rejectAppUsername = tenantUsername;
    this.rejectAppFields = [];
    this.showRejectAppModal = true;
  }

  toggleRejectField(field: string) {
    const idx = this.rejectAppFields.indexOf(field);
    if (idx === -1) this.rejectAppFields.push(field);
    else this.rejectAppFields.splice(idx, 1);
  }

  isRejectFieldSelected(field: string) { return this.rejectAppFields.includes(field); }

  // PUT /api/landlord/reject-application?tenantUsername=X&rejectedFields=...
  submitRejectApp() {
    if (!this.rejectAppFields.length) { this.showToast('Select at least one field.', 'error'); return; }
    this.rejectingApp = true;
    const params = this.rejectAppFields.map(f => `rejectedFields=${f}`).join('&');
    this.sub(
      this.http.put(`${API}/landlord/reject-application?tenantUsername=${this.rejectAppUsername}&${params}`,
        {}, { headers: this.headers(), responseType: 'text' }),
      (msg: any) => {
        this.showToast(msg || 'Application rejected!', 'success');
        this.rejectingApp = false;
        this.showRejectAppModal = false;
        this.loadPendingTenants();
      },
      (err: any) => { this.showToast(err?.error || 'Failed.', 'error'); this.rejectingApp = false; }
    );
  }

  /* ================= ACTIVATE BILLING ================= */
  openActivateBillingModal(tenant: any) {
    this.activateBillingTenantId = tenant.id;
    this.activateBillingForm = {
      tenant_id: tenant.id,
      tenant_type: '',
      start_date: null,
      initial_meter_reading: null
    };
    this.showActivateBillingModal = true;
  }

  // POST /api/landlord/activate-tenant-billing
  submitActivateBilling() {
    if (!this.activateBillingForm.tenant_type || !this.activateBillingForm.start_date || this.activateBillingForm.initial_meter_reading === null) {
      this.showToast('Please fill all fields.', 'error');
      return;
    }
    this.activatingBilling = true;
    this.sub(
      this.http.post(`${API}/landlord/activate-tenant-billing`, this.activateBillingForm, {
        headers: this.headers(), responseType: 'text'
      }),
      (msg: any) => {
        this.showToast(msg || 'Billing activated!', 'success');
        this.activatingBilling = false;
        this.showActivateBillingModal = false;
        this.loadApprovedTenants();
      },
      (err: any) => { this.showToast(err?.error || 'Failed.', 'error'); this.activatingBilling = false; }
    );
  }

  /* ================= GENERATE BILL ================= */
  openGenerateBillModal(tenant: any) {
    this.generateBillTenantId = tenant.id;
    this.generateBillTenantName = tenant.full_name || tenant.username;
    this.currentReading = null;
    this.showGenerateBillModal = true;
  }

  // POST /api/landlord/generate-single-payer-bill?tenantId=X&currentReading=Y
  submitGenerateBill() {
    if (this.currentReading === null) { this.showToast('Enter current meter reading.', 'error'); return; }
    this.generatingBill = true;
    this.sub(
      this.http.post(`${API}/landlord/generate-single-payer-bill?tenantId=${this.generateBillTenantId}&currentReading=${this.currentReading}`,
        {}, { headers: this.headers(), responseType: 'text' }),
      (msg: any) => {
        this.showToast(msg || 'Bill generated!', 'success');
        this.generatingBill = false;
        this.showGenerateBillModal = false;
      },
      (err: any) => { this.showToast(err?.error || 'Failed.', 'error'); this.generatingBill = false; }
    );
  }

  /* ================= BILL SEARCH ================= */
  // POST /api/landlord/search-bills-for-landlord
  searchBills() {
    this.billsLoading = true;
    this.sub(
      this.http.post(`${API}/landlord/search-bills-for-landlord`, this.billFilter, { headers: this.headers() }),
      (d: any) => {
        this.bills = d || [];
        this.dashboardStats.billsPending = this.bills.filter((b: any) => b.paymentStatus !== 'SUCCESS').length;
        this.billsLoading = false;
      },
      (err: any) => { this.showToast(err?.error || 'Failed to load bills.', 'error'); this.billsLoading = false; }
    );
  }

  clearBillFilters() {
    this.billFilter = { month: '', billStatus: '', paymentStatus: '', tenantId: null };
    this.searchBills();
  }

  getBillStatusClass(s: string) {
    const map: any = { SENT: 'chip-sent', PAID: 'chip-paid', OVERDUE: 'chip-overdue', DRAFT: 'chip-pending' };
    return map[s] || 'chip-pending';
  }

  getPaymentStatusClass(s: string) { return s === 'SUCCESS' ? 'chip-paid' : 'chip-failed'; }

  /* ================= TENANTS WITHOUT BILLS ================= */
  // GET /api/landlord/tenants-without-bills?month=YYYY-MM
  loadTenantsWithoutBills() {
    if (!this.twbMonth) { this.showToast('Please select a month.', 'error'); return; }
    this.twbLoading = true;
    this.sub(
      this.http.get(`${API}/landlord/tenants-without-bills?month=${this.twbMonth}`, { headers: this.headers() }),
      (d: any) => { this.tenantsWithoutBills = d; this.twbLoading = false; },
      (e: any) => { this.showToast(e?.error || 'Failed.', 'error'); this.twbLoading = false; }
    );
  }

  /* ================= CONFIRM VACATE ================= */
  openConfirmVacateModal(username: string) {
    this.vacateConfirmUsername = username;
    this.showConfirmVacateModal = true;
  }

  // PUT /api/landlord/confirm-vacate?tenantUsername=X
  confirmVacate() {
    this.confirmingVacate = true;
    this.sub(
      this.http.put(`${API}/landlord/confirm-vacate?tenantUsername=${this.vacateConfirmUsername}`,
        {}, { headers: this.headers(), responseType: 'text' }),
      (msg: any) => {
        this.showToast(msg || 'Vacate confirmed!', 'success');
        this.confirmingVacate = false;
        this.showConfirmVacateModal = false;
        this.loadVacateTenants();
        this.loadApprovedTenants();
      },
      (err: any) => { this.showToast(err?.error || 'Failed.', 'error'); this.confirmingVacate = false; }
    );
  }

  /* ================= TERMINATE TENANT ================= */
  openTerminateModal(username: string) {
    this.terminateUsername = username;
    this.showTerminateModal = true;
  }

  // PUT /api/landlord/terminate-tenant?tenantUsername=X
  confirmTerminate() {
    this.terminating = true;
    this.sub(
      this.http.put(`${API}/landlord/terminate-tenant?tenantUsername=${this.terminateUsername}`,
        {}, { headers: this.headers(), responseType: 'text' }),
      (msg: any) => {
        this.showToast(msg || 'Tenant terminated.', 'success');
        this.terminating = false;
        this.showTerminateModal = false;
        this.loadApprovedTenants();
        this.loadVacateTenants();
      },
      (err: any) => { this.showToast(err?.error || 'Failed.', 'error'); this.terminating = false; }
    );
  }

  /* ================= UPDATE TENANT DETAILS ================= */
  openUpdateTenantModal(tenant: any) {
    this.updateTenantUsername = tenant.username;
    this.updateTenantForm = {
      current_address: tenant.current_address || '',
      lease_start_date: tenant.lease_start_date || null,
      lease_end_date: tenant.lease_end_date || null,
      monthly_rent: tenant.monthly_rent || null
    };
    this.showUpdateTenantModal = true;
  }

  // PUT /api/landlord/update-tenant-details?tenantUsername=X
  submitUpdateTenant() {
    this.updatingTenant = true;
    this.sub(
      this.http.put(`${API}/landlord/update-tenant-details?tenantUsername=${this.updateTenantUsername}`,
        this.updateTenantForm, { headers: this.headers(), responseType: 'text' }),
      (msg: any) => {
        this.showToast(msg || 'Tenant updated!', 'success');
        this.updatingTenant = false;
        this.showUpdateTenantModal = false;
        this.loadApprovedTenants();
      },
      (err: any) => { this.showToast(err?.error || 'Failed.', 'error'); this.updatingTenant = false; }
    );
  }

  /* ================= TENANT STATUS HELPERS ================= */
  hasBillingActivated(tenant: any) { return tenant.billing_active; }
  hasBillingConfigured(tenant: any) { return tenant.billing_configured; }

  getTenantStatusClass(status: string) {
    const map: any = {
      APPROVED: 'pill-green',
      PENDING: 'pill-yellow',
      FIELDS_REJECTED: 'pill-red',
      ALL_FIELDS_APPROVED: 'pill-blue',
      TERMS_PENDING: 'pill-yellow',
      TERMS_PARTIALLY_ACCEPTED: 'pill-yellow',
      VACATE_REQUESTED: 'pill-orange',
      ESCALATED: 'pill-red'
    };
    return map[status] || 'pill-yellow';
  }

  showTenantActionsForPending(tenant: any) {
    return tenant.request_status === 'PENDING';
  }

  showSendProposalBtn(tenant: any) {
    return tenant.request_status === 'ALL_FIELDS_APPROVED';
  }

  showResendTcBtn(tenant: any) {
    return tenant.request_status === 'TERMS_PARTIALLY_ACCEPTED';
  }

  showViewTcBtn(tenant: any) {
    return ['TERMS_PENDING', 'TERMS_PARTIALLY_ACCEPTED'].includes(tenant.request_status);
  }
}