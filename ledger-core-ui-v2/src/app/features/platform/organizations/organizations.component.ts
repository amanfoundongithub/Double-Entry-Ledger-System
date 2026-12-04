import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Tenant, TenantStatus } from '../../../core/models/identity.models';
import { IdentityApiService } from '../../../core/services/identity-api.service';
import { NotificationService } from '../../../core/services/notification.service';
import { IconComponent } from '../../../shared/ui/icon.component';
import { ModalComponent } from '../../../shared/ui/modal.component';

interface CreatedAdmin {
  tenantId: string;
  email: string;
  password: string;
}

@Component({
  selector: 'app-organizations',
  standalone: true,
  imports: [DatePipe, FormsModule, RouterLink, IconComponent, ModalComponent],
  templateUrl: './organizations.component.html',
})
export class OrganizationsComponent implements OnInit {
  private readonly api = inject(IdentityApiService);
  private readonly notifications = inject(NotificationService);

  protected readonly tenants = signal<Tenant[]>([]);
  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly search = signal('');
  protected readonly statusFilter = signal<TenantStatus | ''>('');
  protected readonly creating = signal(false);
  protected readonly suspending = signal<Tenant | null>(null);
  protected readonly created = signal<CreatedAdmin | null>(null);
  protected readonly copied = signal(false);

  protected id = '';
  protected name = '';
  protected legalName = '';
  protected contactEmail = '';
  protected adminEmail = '';
  protected adminName = '';
  protected adminPassword = '';
  protected suspendReason = '';
  private previousName = '';

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.api.listTenants({ q: this.search(), status: this.statusFilter(), size: 100 }).subscribe({
      next: (page) => {
        this.tenants.set(page.content);
        this.loading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.loading.set(false);
        this.notifications.fromHttpError(error, 'Failed to Load Organizations');
      },
    });
  }

  protected setStatus(status: TenantStatus | ''): void {
    this.statusFilter.set(status);
    this.load();
  }

  protected openCreate(): void {
    this.id = '';
    this.name = '';
    this.legalName = '';
    this.contactEmail = '';
    this.adminEmail = '';
    this.adminName = '';
    this.adminPassword = '';
    this.creating.set(true);
  }

  /** Suggests an ID from the name until the user edits the ID themselves. */
  protected suggestId(): void {
    if (!this.id || this.id === this.slug(this.previousName)) {
      this.id = this.slug(this.name);
    }
    this.previousName = this.name;
  }

  protected create(): void {
    if (!this.id.trim() || !this.name.trim() || !this.adminEmail.trim() || !this.adminName.trim()) {
      this.notifications.error('Organization ID, name and the first administrator are required.', 'Check Details');
      return;
    }
    this.saving.set(true);
    this.api
      .createTenant({
        id: this.id.trim().toLowerCase(),
        name: this.name.trim(),
        legalName: this.legalName.trim() || undefined,
        contactEmail: this.contactEmail.trim() || undefined,
        admin: {
          email: this.adminEmail.trim(),
          displayName: this.adminName.trim(),
          password: this.adminPassword || undefined,
        },
      })
      .subscribe({
        next: (result) => {
          this.saving.set(false);
          this.creating.set(false);
          this.notifications.success(`${result.tenant.name} is ready.`, 'Organization Created');
          if (result.temporaryPassword) {
            this.created.set({ tenantId: result.tenant.id, email: result.admin.email, password: result.temporaryPassword });
          }
          this.load();
        },
        error: (error: HttpErrorResponse) => {
          this.saving.set(false);
          this.notifications.fromHttpError(error, 'Create Organization Failed');
        },
      });
  }

  protected suspend(): void {
    const tenant = this.suspending();
    if (!tenant) {
      return;
    }
    if (!this.suspendReason.trim()) {
      this.notifications.error('Enter a reason for the suspension.', 'Reason Required');
      return;
    }
    this.saving.set(true);
    this.api.suspendTenant(tenant.id, this.suspendReason.trim()).subscribe({
      next: (updated) => {
        this.saving.set(false);
        this.suspending.set(null);
        this.replace(updated);
        this.notifications.success(`${updated.name} is suspended; its users are signed out.`, 'Organization Suspended');
      },
      error: (error: HttpErrorResponse) => {
        this.saving.set(false);
        this.notifications.fromHttpError(error, 'Suspend Failed');
      },
    });
  }

  protected activate(tenant: Tenant): void {
    this.api.activateTenant(tenant.id).subscribe({
      next: (updated) => {
        this.replace(updated);
        this.notifications.success(`${updated.name} is active again.`, 'Organization Activated');
      },
      error: (error: HttpErrorResponse) => this.notifications.fromHttpError(error, 'Activate Failed'),
    });
  }

  protected openSuspend(tenant: Tenant): void {
    this.suspendReason = '';
    this.suspending.set(tenant);
  }

  protected async copyPassword(): Promise<void> {
    const value = this.created()?.password;
    if (!value) {
      return;
    }
    try {
      await navigator.clipboard.writeText(value);
      this.copied.set(true);
      setTimeout(() => this.copied.set(false), 1800);
    } catch {
      this.notifications.info('Select the password and copy it manually.', 'Copy Unavailable');
    }
  }

  protected closeCreated(): void {
    this.created.set(null);
    this.copied.set(false);
  }

  private replace(updated: Tenant): void {
    this.tenants.update((tenants) => tenants.map((tenant) => (tenant.id === updated.id ? updated : tenant)));
  }

  private slug(value: string): string {
    return value
      .toLowerCase()
      .replace(/[^a-z0-9]+/g, '-')
      .replace(/^-+|-+$/g, '')
      .slice(0, 40);
  }
}
