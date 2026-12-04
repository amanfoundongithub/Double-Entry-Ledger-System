import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ProblemDetail } from '../../core/models/ledger.models';
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';
import { IconComponent } from '../../shared/ui/icon.component';

@Component({
  selector: 'app-change-password',
  standalone: true,
  imports: [FormsModule, IconComponent],
  templateUrl: './change-password.component.html',
})
export class ChangePasswordComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly notifications = inject(NotificationService);

  protected readonly forced = this.auth.mustChangePassword();
  protected readonly currentPassword = signal('');
  protected readonly newPassword = signal('');
  protected readonly confirmPassword = signal('');
  protected readonly submitting = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly rules = computed(() => {
    const value = this.newPassword();
    return [
      { label: 'At least 10 characters', met: value.length >= 10 },
      { label: 'Contains a letter', met: /\p{L}/u.test(value) },
      { label: 'Contains a digit', met: /\d/.test(value) },
      { label: 'Matches the confirmation', met: value.length > 0 && value === this.confirmPassword() },
    ];
  });

  protected readonly strength = computed(() => {
    const value = this.newPassword();
    let score = this.rules().slice(0, 3).filter((rule) => rule.met).length;
    if (value.length >= 14) {
      score += 1;
    }
    return score;
  });

  protected readonly canSubmit = computed(
    () => !!this.currentPassword() && this.rules().every((rule) => rule.met) && !this.submitting()
  );

  protected submit(): void {
    if (!this.canSubmit()) {
      return;
    }
    this.submitting.set(true);
    this.error.set(null);
    this.auth.changePassword(this.currentPassword(), this.newPassword()).subscribe({
      next: () => {
        this.submitting.set(false);
        this.notifications.success('Your password was updated.', 'Password Changed');
        void this.router.navigateByUrl('/dashboard');
      },
      error: (error: HttpErrorResponse) => {
        this.submitting.set(false);
        this.error.set((error.error as ProblemDetail | null)?.detail ?? 'Unable to change the password.');
      },
    });
  }

  protected cancel(): void {
    if (this.forced) {
      this.auth.logout();
    } else {
      void this.router.navigateByUrl('/dashboard');
    }
  }
}
