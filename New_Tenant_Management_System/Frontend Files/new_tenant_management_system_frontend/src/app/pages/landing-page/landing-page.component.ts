import { Component, OnInit, HostListener } from '@angular/core';
import { Router } from '@angular/router';

@Component({
  selector: 'app-landing-page',
  templateUrl: './landing-page.component.html',
  styleUrls: ['./landing-page.component.css']
})
export class LandingPageComponent implements OnInit {

  scrolled = false;
  menuOpen = false;
  dropdownOpen = false;
  private closeTimer: any = null;

  constructor(private router: Router) {}

  ngOnInit(): void {
    window.scrollTo({ top: 0, behavior: 'instant' });
  }

  @HostListener('window:scroll')
  onScroll(): void {
    this.scrolled = window.scrollY > 50;
  }

  openDropdown(): void {
    if (this.closeTimer) { clearTimeout(this.closeTimer); this.closeTimer = null; }
    this.dropdownOpen = true;
  }

  scheduleClose(): void {
    this.closeTimer = setTimeout(() => { this.dropdownOpen = false; }, 150);
  }

  cancelClose(): void {
    if (this.closeTimer) { clearTimeout(this.closeTimer); this.closeTimer = null; }
  }

  goToLogin(): void { this.router.navigate(['/login']); }
  goToRegister(): void { this.router.navigate(['/login'], { queryParams: { screen: 'register' } }); }
  goToLandlordServices(): void { this.dropdownOpen = false; this.router.navigate(['/landlord-services']); }
  scrollTo(id: string): void { document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' }); }
  closeMenu(): void { this.menuOpen = false; this.dropdownOpen = false; }
}