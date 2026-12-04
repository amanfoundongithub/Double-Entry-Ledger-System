import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ProblemDetail } from '../../core/models/ledger.models';
import { AuthService } from '../../core/services/auth.service';
import { ThemeService } from '../../core/services/theme.service';
import { IconComponent } from '../../shared/ui/icon.component';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule, IconComponent],
  templateUrl: './login.component.html',
})
export class LoginComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  protected readonly themeService = inject(ThemeService);

  // Bound from the query string by withComponentInputBinding().
  readonly returnUrl = input<string>();
  readonly reason = input<string>();

  protected tenantId = this.auth.lastTenantId();
  protected email = '';
  protected password = '';

  protected readonly showPassword = signal(false);
  protected readonly submitting = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly shaking = signal(false);

  protected readonly highlights = [
    { icon: 'shield' as const, text: 'Role-based access for every team member' },
    { icon: 'building' as const, text: 'Isolated ledgers for each organization' },
    { icon: 'audit' as const, text: 'A complete audit trail of every change' },
  ];

  protected submit(): void {
    if (!this.tenantId.trim() || !this.email.trim() || !this.password) {
      this.fail('Enter your organization, email and password.');
      return;
    }

    this.submitting.set(true);
    this.error.set(null);
    this.auth.login(this.tenantId, this.email, this.password).subscribe({
      next: (response) => {
        this.submitting.set(false);
        const target = response.session.user.mustChangePassword ? '/change-password' : this.safeReturnUrl();
        void this.router.navigateByUrl(target);
      },
      error: (error: HttpErrorResponse) => {
        this.submitting.set(false);
        this.password = '';
        const problem = error.error as ProblemDetail | null;
        this.fail(problem?.detail ?? 'Unable to reach the ledger service. Try again in a moment.');
      },
    });
  }

  private fail(message: string): void {
    this.error.set(message);
    this.shaking.set(false);
    // Re-apply the class on the next frame so the animation replays on repeated failures.
    requestAnimationFrame(() => {
      this.shaking.set(true);
      setTimeout(() => this.shaking.set(false), 520);
    });
  }

  /** Only follow in-app paths so a crafted link cannot redirect users elsewhere. */
  private safeReturnUrl(): string {
    const target = this.returnUrl();
    return target && target.startsWith('/') && !target.startsWith('//') ? target : '/dashboard';
  }
}
