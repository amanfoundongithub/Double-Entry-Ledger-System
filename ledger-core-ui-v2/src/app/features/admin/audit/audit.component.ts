import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, input, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuditAction, AuditEvent } from '../../../core/models/identity.models';
import { AuthService } from '../../../core/services/auth.service';
import { IdentityApiService } from '../../../core/services/identity-api.service';
import { NotificationService } from '../../../core/services/notification.service';
import { IconComponent, IconName } from '../../../shared/ui/icon.component';

const ACTIONS: AuditAction[] = [
  'LOGIN_SUCCEEDED', 'LOGIN_FAILED', 'ACCOUNT_LOCKED', 'PASSWORD_CHANGED', 'PASSWORD_RESET',
  'TENANT_CREATED', 'TENANT_UPDATED', 'TENANT_SUSPENDED', 'TENANT_ACTIVATED',
  'USER_CREATED', 'USER_UPDATED', 'USER_ROLES_CHANGED', 'USER_DISABLED', 'USER_ENABLED', 'USER_UNLOCKED',
  'ACCESS_DENIED',
];

@Component({
  selector: 'app-audit',
  standalone: true,
  imports: [DatePipe, FormsModule, IconComponent],
  templateUrl: './audit.component.html',
})
export class AuditComponent implements OnInit {
  private readonly api = inject(IdentityApiService);
  private readonly notifications = inject(NotificationService);
  private readonly auth = inject(AuthService);

  readonly tenant = input<string>();

  protected readonly actions = ACTIONS;
  protected readonly events = signal<AuditEvent[]>([]);
  protected readonly loading = signal(true);
  protected readonly page = signal(0);
  protected readonly totalPages = signal(0);
  protected readonly totalElements = signal(0);
  protected readonly action = signal<AuditAction | ''>('');

  private readonly scoped = computed(() => (this.auth.isPlatformOperator() ? this.tenant() : undefined));

  ngOnInit(): void {
    this.load();
  }

  protected load(page = 0): void {
    this.loading.set(true);
    this.api.listAuditEvents(this.action(), page, this.scoped()).subscribe({
      next: (result) => {
        this.events.set(result.content);
        this.page.set(result.number);
        this.totalPages.set(result.totalPages);
        this.totalElements.set(result.totalElements);
        this.loading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.loading.set(false);
        this.notifications.fromHttpError(error, 'Failed to Load Audit Trail');
      },
    });
  }

  protected setAction(action: AuditAction | ''): void {
    this.action.set(action);
    this.load(0);
  }

  protected label(action: AuditAction): string {
    return action
      .toLowerCase()
      .split('_')
      .map((part, index) => (index === 0 ? part.charAt(0).toUpperCase() + part.slice(1) : part))
      .join(' ');
  }

  protected tone(action: AuditAction): 'success' | 'danger' | 'warning' | 'info' | 'brand' {
    switch (action) {
      case 'LOGIN_SUCCEEDED':
      case 'USER_ENABLED':
      case 'USER_UNLOCKED':
      case 'TENANT_ACTIVATED':
        return 'success';
      case 'LOGIN_FAILED':
      case 'ACCOUNT_LOCKED':
      case 'ACCESS_DENIED':
      case 'USER_DISABLED':
      case 'TENANT_SUSPENDED':
        return 'danger';
      case 'PASSWORD_CHANGED':
      case 'PASSWORD_RESET':
        return 'warning';
      case 'USER_ROLES_CHANGED':
        return 'info';
      default:
        return 'brand';
    }
  }

  protected icon(action: AuditAction): IconName {
    if (action.startsWith('LOGIN')) {
      return 'key';
    }
    if (action.startsWith('TENANT')) {
      return 'building';
    }
    if (action.startsWith('PASSWORD') || action === 'ACCOUNT_LOCKED') {
      return 'lock';
    }
    if (action === 'ACCESS_DENIED') {
      return 'ban';
    }
    return 'users';
  }
}
