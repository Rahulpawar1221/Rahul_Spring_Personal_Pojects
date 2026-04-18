import { Component, OnInit } from '@angular/core';
import { Router, ActivatedRoute } from '@angular/router';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { AuthService } from '../../services/auth.service';

export interface AdminDto {
  username: string;
  email: string;
  password: string;
}

export interface AdminRecord {
  id: number;
  username: string;
  email: string;
  role: string;
  active: boolean;
  last_login: string;
  created_at: string;
  created_by: string;
}

export interface LandlordEscalationDto {
  username: string;
  full_name: string;
  email: string;
  phone_number: string;
  property_address: string;
  city: string;
  state: string;
  pincode: string;
  escalation_reason: string;
  escalated_at: string;
  days_since_escalation: number;
  rejected_by?: string;
  rejected_reason?: string;
}

export interface ReassignDto {
  admin_username: string;
}

@Component({
  selector: 'app-super-admin-dashboard',
  templateUrl: './super-admin-dashboard.component.html',
  styleUrls: ['./super-admin-dashboard.component.css']
})
export class SuperAdminDashboardComponent implements OnInit {

  // ── View state ──
  currentView: string = 'overview';
  superAdminUsername: string = '';

  // ── Counts ──
  activeAdminCount: number = 0;
  inactiveAdminCount: number = 0;
  escalatedLandlordCount: number = 0;
  countsLoading: boolean = true;

  // ── Data ──
  allAdmins: AdminRecord[] = [];
  escalatedLandlords: LandlordEscalationDto[] = [];

  // ── Loading ──
  loading: boolean = false;

  // ── Selected detail ──
  selectedLandlord: LandlordEscalationDto | null = null;

  // ── Create Admin form ──
  showCreateAdminModal: boolean = false;
  createForm: AdminDto = { username: '', email: '', password: '' };
  createError: string = '';
  createSuccess: string = '';
  createLoading: boolean = false;
  showCreatePassword: boolean = false;

  // ── Deactivate / Activate modal ──
  showToggleModal: boolean = false;
  toggleTarget: AdminRecord | null = null;
  toggleLoading: boolean = false;
  toggleAction: 'activate' | 'deactivate' = 'deactivate';

  // ── Approve direct modal ──
  showApproveModal: boolean = false;
  approveTarget: LandlordEscalationDto | null = null;
  approveLoading: boolean = false;

  // ── Reassign modal ──
  showReassignModal: boolean = false;
  reassignTarget: LandlordEscalationDto | null = null;
  reassignForm: ReassignDto = { admin_username: '' };
  reassignError: string = '';
  reassignSuccess: string = '';
  reassignLoading: boolean = false;

  // ── Toast ──
  actionMessage: string = '';
  actionType: 'success' | 'error' | '' = '';

  private readonly BASE = 'http://localhost:8080/api/super-admin';
  private countsDone = 0;

  constructor(
    private http: HttpClient,
    private router: Router,
    private route: ActivatedRoute,
    private authService: AuthService
  ) {}

  ngOnInit(): void {
    this.superAdminUsername = this.authService.getUsername() || 'super_admin';

    this.route.queryParams.subscribe(params => {
      const view = params['view'] || 'overview';
      this.currentView = view;
      if (view !== 'overview') this.loadViewData(view);
    });

    this.loadAllCounts();
  }

  // ── Navigation ──
  navigateTo(view: string): void {
    this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { view },
      queryParamsHandling: 'merge'
    });
    this.loadViewData(view);
    this.actionMessage = '';
    this.selectedLandlord = null;
  }

  loadViewData(view: string): void {
    if (view === 'admins') this.loadAllAdmins();
    if (view === 'escalations') this.loadEscalatedLandlords();
  }

  private getHeaders(): HttpHeaders {
    return new HttpHeaders({ Authorization: `Bearer ${this.authService.getToken() || ''}` });
  }

  // ── Counts ──
  loadAllCounts(): void {
    this.countsLoading = true;
    this.countsDone = 0;

    // All admins for active/inactive count
    this.http.get<AdminRecord[]>(`${this.BASE}/get-all-admins`, { headers: this.getHeaders() }).subscribe({
      next: d => {
        this.activeAdminCount   = d.filter(a => a.active).length;
        this.inactiveAdminCount = d.filter(a => !a.active).length;
        this.allAdmins = d;
        this.checkDone();
      },
      error: () => { this.activeAdminCount = 0; this.inactiveAdminCount = 0; this.checkDone(); }
    });

    this.http.get<LandlordEscalationDto[]>(`${this.BASE}/escalated-landlords`, { headers: this.getHeaders() }).subscribe({
      next: d => { this.escalatedLandlordCount = d.length; this.checkDone(); },
      error: () => { this.escalatedLandlordCount = 0; this.checkDone(); }
    });
  }

  private checkDone(): void {
    this.countsDone++;
    if (this.countsDone >= 2) this.countsLoading = false;
  }

  // ── Load all admins ──
  loadAllAdmins(): void {
    this.loading = true;
    this.http.get<AdminRecord[]>(`${this.BASE}/get-all-admins`, { headers: this.getHeaders() }).subscribe({
      next: d => {
        this.allAdmins = d;
        this.activeAdminCount   = d.filter(a => a.active).length;
        this.inactiveAdminCount = d.filter(a => !a.active).length;
        this.loading = false;
      },
      error: () => { this.allAdmins = []; this.loading = false; }
    });
  }

  // ── Load escalated landlords ──
  loadEscalatedLandlords(): void {
    this.loading = true;
    this.http.get<LandlordEscalationDto[]>(`${this.BASE}/escalated-landlords`, { headers: this.getHeaders() }).subscribe({
      next: d => { this.escalatedLandlords = d; this.escalatedLandlordCount = d.length; this.loading = false; },
      error: () => { this.escalatedLandlords = []; this.loading = false; }
    });
  }

  // ── Create Admin ──
  openCreateAdminModal(): void {
    this.createForm = { username: '', email: '', password: '' };
    this.createError = '';
    this.createSuccess = '';
    this.showCreateAdminModal = true;
  }

  closeCreateAdminModal(): void {
    this.showCreateAdminModal = false;
  }

  submitCreateAdmin(): void {
    if (!this.createForm.username.trim() || !this.createForm.email.trim() || !this.createForm.password.trim()) {
      this.createError = 'All fields are required.'; return;
    }
    this.createLoading = true;
    this.http.post(`${this.BASE}/create-admin`, this.createForm, {
      headers: this.getHeaders(), responseType: 'text'
    }).subscribe({
      next: () => {
        this.createSuccess = 'Admin created successfully!';
        this.createLoading = false;
        setTimeout(() => {
          this.closeCreateAdminModal();
          this.loadAllAdmins();
          this.loadAllCounts();
        }, 1200);
      },
      error: (e) => { this.createError = e.error || 'Failed to create admin.'; this.createLoading = false; }
    });
  }

  // ── Toggle Admin Active/Inactive ──
  openToggleModal(admin: AdminRecord): void {
    this.toggleTarget = admin;
    this.toggleAction = admin.active ? 'deactivate' : 'activate';
    this.showToggleModal = true;
  }

  closeToggleModal(): void {
    this.showToggleModal = false;
    this.toggleTarget = null;
  }

  confirmToggle(): void {
    if (!this.toggleTarget) return;
    this.toggleLoading = true;
    const url = this.toggleAction === 'deactivate'
      ? `${this.BASE}/deactivate-admin?username=${this.toggleTarget.username}`
      : `${this.BASE}/activate-admin?username=${this.toggleTarget.username}`;

    this.http.put(url, {}, { headers: this.getHeaders(), responseType: 'text' }).subscribe({
      next: () => {
        this.toggleLoading = false;
        this.closeToggleModal();
        const msg = this.toggleAction === 'deactivate' ? 'Admin deactivated successfully.' : 'Admin activated successfully.';
        this.showToast(msg, 'success');
        this.loadAllAdmins();
        this.loadAllCounts();
      },
      error: (e) => {
        this.toggleLoading = false;
        this.closeToggleModal();
        this.showToast(e.error || 'Action failed.', 'error');
      }
    });
  }

  // ── Approve Landlord Direct ──
  openApproveModal(landlord: LandlordEscalationDto): void {
    this.approveTarget = landlord;
    this.showApproveModal = true;
  }

  closeApproveModal(): void {
    this.showApproveModal = false;
    this.approveTarget = null;
  }

  confirmApproveDirect(): void {
    if (!this.approveTarget) return;
    this.approveLoading = true;
    this.http.put(`${this.BASE}/approve-landlord-direct?username=${this.approveTarget.username}`,
      {}, { headers: this.getHeaders(), responseType: 'text' }
    ).subscribe({
      next: () => {
        this.approveLoading = false;
        this.closeApproveModal();
        this.showToast('Landlord approved directly by Super Admin!', 'success');
        this.loadEscalatedLandlords();
        this.loadAllCounts();
        this.selectedLandlord = null;
      },
      error: (e) => {
        this.approveLoading = false;
        this.closeApproveModal();
        this.showToast(e.error || 'Approval failed.', 'error');
      }
    });
  }

  // ── Reassign Landlord ──
  openReassignModal(landlord: LandlordEscalationDto): void {
    this.reassignTarget = landlord;
    this.reassignForm = { admin_username: '' };
    this.reassignError = '';
    this.reassignSuccess = '';
    this.showReassignModal = true;
  }

  closeReassignModal(): void {
    this.showReassignModal = false;
    this.reassignTarget = null;
  }

  submitReassign(): void {
    if (!this.reassignForm.admin_username.trim()) {
      this.reassignError = 'Please enter an admin username.'; return;
    }
    this.reassignLoading = true;
    this.http.put(
      `${this.BASE}/reassign-landlord?landlordUsername=${this.reassignTarget!.username}`,
      this.reassignForm,
      { headers: this.getHeaders(), responseType: 'text' }
    ).subscribe({
      next: () => {
        this.reassignSuccess = 'Landlord reassigned successfully. Both parties notified.';
        this.reassignLoading = false;
        setTimeout(() => {
          this.closeReassignModal();
          this.loadEscalatedLandlords();
          this.loadAllCounts();
          this.selectedLandlord = null;
        }, 1400);
      },
      error: (e) => { this.reassignError = e.error || 'Reassignment failed.'; this.reassignLoading = false; }
    });
  }

  // ── Detail views ──
  viewLandlordDetail(l: LandlordEscalationDto): void { this.selectedLandlord = l; }
  backToList(): void { this.selectedLandlord = null; }

  // ── Helpers ──
  showToast(msg: string, type: 'success' | 'error'): void {
    this.actionMessage = msg;
    this.actionType = type;
    setTimeout(() => { this.actionMessage = ''; this.actionType = ''; }, 4000);
  }

  logout(): void {
    this.authService.clearSession();
    this.router.navigate(['/login']);
  }

  formatDate(d: string): string {
    if (!d) return '—';
    return new Date(d).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
  }

  getActiveAdmins(): AdminRecord[] { return this.allAdmins.filter(a => a.active); }
  getInactiveAdmins(): AdminRecord[] { return this.allAdmins.filter(a => !a.active); }
}