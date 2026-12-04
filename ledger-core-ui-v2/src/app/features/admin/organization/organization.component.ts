import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Tenant } from '../../../core/models/identity.models';
import { IdentityApiService } from '../../../core/services/identity-api.service';
import { NotificationService } from '../../../core/services/notification.service';

@Component({
  selector: 'app-organization',
  standalone: true,
  imports: [DatePipe, FormsModule],
  templateUrl: './organization.component.html',
})
export class OrganizationComponent implements OnInit {
  private readonly api = inject(IdentityApiService);
  private readonly notifications = inject(NotificationService);

  protected readonly tenant = signal<Tenant | null>(null);
  protected readonly loading = signal(true);
  protected readonly saving = signal(false);

  protected name = '';
  protected legalName = '';
  protected contactEmail = '';

  ngOnInit(): void {
    this.api.getCurrentTenant().subscribe({
      next: (tenant) => {
        this.apply(tenant);
        this.loading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.loading.set(false);
        this.notifications.fromHttpError(error, 'Failed to Load Organization');
      },
    });
  }

  protected save(): void {
    if (!this.name.trim()) {
      this.notifications.error('The organization needs a name.', 'Name Required');
      return;
    }
    this.saving.set(true);
    this.api
      .updateCurrentTenant({
        name: this.name.trim(),
        legalName: this.legalName.trim() || undefined,
        contactEmail: this.contactEmail.trim() || undefined,
      })
      .subscribe({
        next: (tenant) => {
          this.apply(tenant);
          this.saving.set(false);
          this.notifications.success('Organization details saved.', 'Organization Updated');
        },
        error: (error: HttpErrorResponse) => {
          this.saving.set(false);
          this.notifications.fromHttpError(error, 'Update Failed');
        },
      });
  }

  private apply(tenant: Tenant): void {
    this.tenant.set(tenant);
    this.name = tenant.name;
    this.legalName = tenant.legalName ?? '';
    this.contactEmail = tenant.contactEmail ?? '';
  }
}
