import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, input, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { RoleInfo, RoleName, User, UserStatus } from '../../../core/models/identity.models';
import { AuthService } from '../../../core/services/auth.service';
import { IdentityApiService } from '../../../core/services/identity-api.service';
import { NotificationService } from '../../../core/services/notification.service';
import { CanDirective } from '../../../shared/directives/can.directive';
import { IconComponent } from '../../../shared/ui/icon.component';
import { ModalComponent } from '../../../shared/ui/modal.component';

interface RevealedPassword {
  email: string;
  password: string;
}

@Component({
  selector: 'app-users',
  standalone: true,
  imports: [DatePipe, FormsModule, RouterLink, IconComponent, ModalComponent, CanDirective],
  templateUrl: './users.component.html',
})
export class UsersComponent implements OnInit {
  private readonly api = inject(IdentityApiService);
  private readonly notifications = inject(NotificationService);
  protected readonly auth = inject(AuthService);

  /** Platform operators target another organization with ?tenant=<id>. */
  readonly tenant = input<string>();

  protected readonly users = signal<User[]>([]);
  protected readonly roles = signal<RoleInfo[]>([]);
  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly search = signal('');
  protected readonly statusFilter = signal<UserStatus | ''>('');
  protected readonly roleFilter = signal<RoleName | ''>('');

  protected readonly creating = signal(false);
  protected readonly editing = signal<User | null>(null);
  protected readonly revealed = signal<RevealedPassword | null>(null);
  protected readonly copied = signal(false);

  protected readonly scopedTenant = computed(() => (this.auth.isPlatformOperator() ? this.tenant() : undefined));
  protected readonly organizationLabel = computed(() => this.scopedTenant() ?? this.auth.tenant()?.id ?? '');
  protected readonly assignableRoles = computed(() => this.roles().filter((role) => role.assignable));

  protected newEmail = '';
  protected newName = '';
  protected newPassword = '';
  protected newRoles: RoleName[] = [];
  protected editName = '';
  protected editRoles: RoleName[] = [];

  ngOnInit(): void {
    this.api.listRoles(this.scopedTenant()).subscribe({
      next: (roles) => this.roles.set(roles),
      error: (error: HttpErrorResponse) => this.notifications.fromHttpError(error, 'Failed to Load Roles'),
    });
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.api
      .listUsers({ q: this.search(), status: this.statusFilter(), role: this.roleFilter() }, this.scopedTenant())
      .subscribe({
        next: (page) => {
          this.users.set(page.content);
          this.loading.set(false);
        },
        error: (error: HttpErrorResponse) => {
          this.loading.set(false);
          this.notifications.fromHttpError(error, 'Failed to Load Users');
        },
      });
  }

  protected setStatus(status: UserStatus | ''): void {
    this.statusFilter.set(status);
    this.load();
  }

  protected setRole(role: RoleName | ''): void {
    this.roleFilter.set(role);
    this.load();
  }

  protected initials(user: User): string {
    return user.displayName
      .split(/\s+/)
      .filter(Boolean)
      .slice(0, 2)
      .map((part) => part[0])
      .join('');
  }

  protected roleLabel(name: RoleName): string {
    return this.roles().find((role) => role.name === name)?.label ?? name;
  }

  protected toggleRole(list: RoleName[], role: RoleName, checked: boolean): RoleName[] {
    return checked ? [...new Set([...list, role])] : list.filter((item) => item !== role);
  }

  protected isSelf(user: User): boolean {
    return user.id === this.auth.user()?.id;
  }

  protected openCreate(): void {
    this.newEmail = '';
    this.newName = '';
    this.newPassword = '';
    this.newRoles = this.assignableRoles().some((role) => role.name === 'VIEWER') ? ['VIEWER'] : [];
    this.creating.set(true);
  }

  protected create(): void {
    if (!this.newEmail.trim() || !this.newName.trim() || this.newRoles.length === 0) {
      this.notifications.error('Email, name and at least one role are required.', 'Check User Details');
      return;
    }
    this.saving.set(true);
    this.api
      .createUser(
        {
          email: this.newEmail.trim(),
          displayName: this.newName.trim(),
          roles: this.newRoles,
          password: this.newPassword || undefined,
        },
        this.scopedTenant()
      )
      .subscribe({
        next: (result) => {
          this.saving.set(false);
          this.creating.set(false);
          this.notifications.success(`${result.user.email} can now sign in.`, 'User Created');
          this.reveal(result.user.email, result.temporaryPassword);
          this.load();
        },
        error: (error: HttpErrorResponse) => {
          this.saving.set(false);
          this.notifications.fromHttpError(error, 'Create User Failed');
        },
      });
  }

  protected openEdit(user: User): void {
    this.editName = user.displayName;
    this.editRoles = [...user.roles];
    this.editing.set(user);
  }

  protected saveEdit(): void {
    const user = this.editing();
    if (!user) {
      return;
    }
    if (!this.editName.trim() || this.editRoles.length === 0) {
      this.notifications.error('A name and at least one role are required.', 'Check User Details');
      return;
    }
    const nameChanged = this.editName.trim() !== user.displayName;
    const rolesChanged = [...this.editRoles].sort().join() !== [...user.roles].sort().join();
    if (!nameChanged && !rolesChanged) {
      this.editing.set(null);
      return;
    }

    this.saving.set(true);
    const tenant = this.scopedTenant();
    const rename = nameChanged ? this.api.updateUser(user.id, this.editName.trim(), tenant) : null;
    const reassign = (): void => {
      if (!rolesChanged) {
        this.finishEdit();
        return;
      }
      this.api.updateRoles(user.id, this.editRoles, tenant).subscribe({
        next: () => this.finishEdit(),
        error: (error: HttpErrorResponse) => this.failSave(error, 'Update Roles Failed'),
      });
    };

    if (rename) {
      rename.subscribe({ next: reassign, error: (error: HttpErrorResponse) => this.failSave(error, 'Update User Failed') });
    } else {
      reassign();
    }
  }

  protected toggleDisabled(user: User): void {
    const request =
      user.status === 'ACTIVE'
        ? this.api.disableUser(user.id, this.scopedTenant())
        : this.api.enableUser(user.id, this.scopedTenant());
    request.subscribe({
      next: (updated) => {
        this.replace(updated);
        this.notifications.success(
          `${updated.email} is now ${updated.status === 'ACTIVE' ? 'enabled' : 'disabled'}.`,
          updated.status === 'ACTIVE' ? 'User Enabled' : 'User Disabled'
        );
      },
      error: (error: HttpErrorResponse) => this.notifications.fromHttpError(error, 'Update User Failed'),
    });
  }

  protected unlock(user: User): void {
    this.api.unlockUser(user.id, this.scopedTenant()).subscribe({
      next: (updated) => {
        this.replace(updated);
        this.notifications.success(`${updated.email} can sign in again.`, 'Account Unlocked');
      },
      error: (error: HttpErrorResponse) => this.notifications.fromHttpError(error, 'Unlock Failed'),
    });
  }

  protected resetPassword(user: User): void {
    this.api.resetPassword(user.id, this.scopedTenant()).subscribe({
      next: (result) => {
        this.replace(result.user);
        this.reveal(result.user.email, result.temporaryPassword);
      },
      error: (error: HttpErrorResponse) => this.notifications.fromHttpError(error, 'Reset Password Failed'),
    });
  }

  protected async copyPassword(): Promise<void> {
    const value = this.revealed()?.password;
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

  protected closeReveal(): void {
    this.revealed.set(null);
    this.copied.set(false);
  }

  private reveal(email: string, password?: string | null): void {
    if (password) {
      this.revealed.set({ email, password });
    }
  }

  private finishEdit(): void {
    this.saving.set(false);
    this.editing.set(null);
    this.notifications.success('The user was updated.', 'User Updated');
    this.load();
  }

  private failSave(error: HttpErrorResponse, title: string): void {
    this.saving.set(false);
    this.notifications.fromHttpError(error, title);
    this.load();
  }

  private replace(updated: User): void {
    this.users.update((users) => users.map((user) => (user.id === updated.id ? updated : user)));
  }
}
