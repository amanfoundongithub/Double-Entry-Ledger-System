import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, input, OnInit, signal } from '@angular/core';
import { Permission, RoleInfo } from '../../../core/models/identity.models';
import { AuthService } from '../../../core/services/auth.service';
import { IdentityApiService } from '../../../core/services/identity-api.service';
import { NotificationService } from '../../../core/services/notification.service';
import { IconComponent } from '../../../shared/ui/icon.component';

interface PermissionGroup {
  title: string;
  permissions: { id: Permission; label: string }[];
}

const GROUPS: PermissionGroup[] = [
  {
    title: 'Accounts',
    permissions: [
      { id: 'ACCOUNT_READ', label: 'View chart of accounts' },
      { id: 'ACCOUNT_WRITE', label: 'Create and edit accounts' },
    ],
  },
  {
    title: 'Journal',
    permissions: [
      { id: 'JOURNAL_READ', label: 'View journal entries' },
      { id: 'JOURNAL_POST', label: 'Post entries' },
      { id: 'JOURNAL_REVERSE', label: 'Reverse entries' },
    ],
  },
  {
    title: 'Periods',
    permissions: [
      { id: 'PERIOD_READ', label: 'View periods' },
      { id: 'PERIOD_MANAGE', label: 'Create, adjust and close' },
      { id: 'PERIOD_REOPEN', label: 'Reopen and lock' },
    ],
  },
  {
    title: 'Templates',
    permissions: [
      { id: 'TEMPLATE_READ', label: 'View templates' },
      { id: 'TEMPLATE_WRITE', label: 'Create and edit templates' },
      { id: 'TEMPLATE_POST', label: 'Post from templates' },
    ],
  },
  { title: 'Reporting', permissions: [{ id: 'REPORT_READ', label: 'View financial reports' }] },
  {
    title: 'Administration',
    permissions: [
      { id: 'USER_READ', label: 'View users and roles' },
      { id: 'USER_MANAGE', label: 'Manage users' },
      { id: 'AUDIT_READ', label: 'View audit trails' },
      { id: 'TENANT_UPDATE', label: 'Edit organization profile' },
    ],
  },
  { title: 'Platform', permissions: [{ id: 'TENANT_MANAGE', label: 'Manage organizations' }] },
];

@Component({
  selector: 'app-roles',
  standalone: true,
  imports: [IconComponent],
  templateUrl: './roles.component.html',
})
export class RolesComponent implements OnInit {
  private readonly api = inject(IdentityApiService);
  private readonly notifications = inject(NotificationService);
  protected readonly auth = inject(AuthService);

  readonly tenant = input<string>();

  protected readonly roles = signal<RoleInfo[]>([]);
  protected readonly loading = signal(true);
  protected readonly groups = GROUPS;

  protected readonly visibleRoles = computed(() => {
    const platform = this.auth.tenant()?.system === true || !!this.tenant();
    return this.roles().filter((role) => (this.tenant() ? !role.platformRole : role.platformRole === platform));
  });

  protected readonly myRoles = computed(() => new Set(this.auth.roles()));

  ngOnInit(): void {
    const scoped = this.auth.isPlatformOperator() ? this.tenant() : undefined;
    this.api.listRoles(scoped).subscribe({
      next: (roles) => {
        this.roles.set(roles);
        this.loading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.loading.set(false);
        this.notifications.fromHttpError(error, 'Failed to Load Roles');
      },
    });
  }

  protected has(role: RoleInfo, permission: Permission): boolean {
    return role.permissions.includes(permission);
  }

  /** Groups that no visible role grants are hidden to keep the matrix focused. */
  protected relevantGroups(): PermissionGroup[] {
    return this.groups.filter((group) =>
      group.permissions.some((permission) => this.visibleRoles().some((role) => this.has(role, permission.id)))
    );
  }
}
