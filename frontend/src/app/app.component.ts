import { Component } from '@angular/core';
import { RouterOutlet, RouterLink, RouterLinkActive } from '@angular/router';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, CommonModule],
  template: `
    <div class="app-shell">
      <!-- Premium Top Navigation -->
      <nav class="app-navbar">
        <div class="nav-container">
          <div class="nav-brand" routerLink="/">
            <div class="brand-logo">
              <i class="fa-solid fa-cube logo-icon animate-pulse"></i>
            </div>
            <div class="brand-text">
              <span class="brand-name">APEX</span>
              <span class="brand-sub">DIGITAL BANKING</span>
            </div>
          </div>
          
          <div class="nav-links">
            <a routerLink="/dashboard" routerLinkActive="active" class="nav-item">
              <i class="fa-solid fa-chart-line"></i> Dashboard
            </a>
            <a routerLink="/load" routerLinkActive="active" class="nav-item">
              <i class="fa-solid fa-circle-dollar-to-slot"></i> Load Funds
            </a>
            <a routerLink="/transfer" routerLinkActive="active" class="nav-item">
              <i class="fa-solid fa-paper-plane"></i> Transfer
            </a>
          </div>
        </div>
      </nav>

      <!-- Main Layout Body -->
      <main class="app-main-content">
        <div class="content-wrapper">
          <router-outlet></router-outlet>
        </div>
      </main>

      <!-- Premium footer -->
      <footer class="app-footer">
        <div class="footer-container">
          <p>© 2026 Apex Digital Banking Group. Secured via local mock AWS Sandbox.</p>
          <div class="security-badges">
            <span><i class="fa-solid fa-shield-halved"></i> AES-256</span>
            <span><i class="fa-solid fa-lock"></i> Idempotent Safe</span>
          </div>
        </div>
      </footer>
    </div>
  `
})
export class AppComponent {
  title = 'banking-payment-app';
}
