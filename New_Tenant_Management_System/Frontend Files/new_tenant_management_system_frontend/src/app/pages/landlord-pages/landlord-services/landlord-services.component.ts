import { Component, OnInit, HostListener } from '@angular/core';
import { Router } from '@angular/router';

@Component({
  selector: 'app-landlord-services',
  templateUrl: './landlord-services.component.html',
  styleUrls: ['./landlord-services.component.css']
})
export class LandlordServicesComponent implements OnInit {

  scrolled  = false;
  menuOpen  = false;

  // FAQ accordion — each index maps to an faq-item
  faqOpen: boolean[] = [false, false, false, false, false];

  constructor(private router: Router) {}

  ngOnInit(): void {
    // Always scroll to top when landing on this page
    window.scrollTo({ top: 0, behavior: 'instant' });
  }

  @HostListener('window:scroll')
  onScroll(): void {
    this.scrolled = window.scrollY > 50;
  }

  // ── Navigation ────────────────────────────────────────────────────

  goToLogin(): void {
    this.router.navigate(['/login']);
  }

  goToRegisterLandlord(): void {
    this.router.navigate(['/landlord/register']);
  }

  goToTrackApplication(): void {
    this.router.navigate(['/landlord/track-application']);
  }

  closeMenu(): void {
    this.menuOpen = false;
  }

  // ── FAQ accordion ─────────────────────────────────────────────────

  toggleFaq(index: number): void {
    // Close all others, toggle clicked one
    this.faqOpen = this.faqOpen.map((v, i) => (i === index ? !v : false));
  }
}