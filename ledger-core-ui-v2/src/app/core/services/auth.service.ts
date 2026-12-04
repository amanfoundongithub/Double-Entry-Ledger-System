import { HttpClient } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { AuthResponse, Permission, Session } from '../models/identity.models';

const STORAGE_KEY = 'ledger-core-ui.auth';
const LAST_TENANT_KEY = 'ledger-core-ui.last-tenant';

interface StoredAuth {
  accessToken: string;
  expiresAt: string;
  session: Session;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly baseUrl = '/api/v2/auth';

  private readonly stored = signal<StoredAuth | null>(this.read());

  readonly session = computed(() => this.stored()?.session ?? null);
  readonly token = computed(() => this.stored()?.accessToken ?? null);
  readonly user = computed(() => this.session()?.user ?? null);
  readonly tenant = computed(() => this.session()?.tenant ?? null);
  readonly roles = computed(() => this.session()?.roles ?? []);
  readonly permissions = computed(() => new Set<Permission>(this.session()?.permissions ?? []));
  readonly isAuthenticated = computed(() => {
    const current = this.stored();
    return !!current && new Date(current.expiresAt).getTime() > Date.now();
  });
  readonly mustChangePassword = computed(() => this.user()?.mustChangePassword === true);
  readonly isPlatformOperator = computed(() => this.permissions().has('TENANT_MANAGE'));

  /** True when the signed-in user holds every listed permission. */
  can(...required: Permission[]): boolean {
    const held = this.permissions();
    return required.every((permission) => held.has(permission));
  }

  lastTenantId(): string {
    return this.storage()?.getItem(LAST_TENANT_KEY) ?? '';
  }

  login(tenantId: string, email: string, password: string): Observable<AuthResponse> {
    const normalizedTenant = tenantId.trim().toLowerCase();
    return this.http
      .post<AuthResponse>(`${this.baseUrl}/login`, { tenantId: normalizedTenant, email: email.trim(), password })
      .pipe(
        tap((response) => {
          this.storage()?.setItem(LAST_TENANT_KEY, normalizedTenant);
          this.store(response);
        })
      );
  }

  changePassword(currentPassword: string, newPassword: string): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${this.baseUrl}/change-password`, { currentPassword, newPassword })
      .pipe(tap((response) => this.store(response)));
  }

  /** Re-reads the caller's roles and permissions, which can change while signed in. */
  refreshSession(): void {
    if (!this.isAuthenticated()) {
      return;
    }
    this.http.get<Session>(`${this.baseUrl}/me`).subscribe({
      next: (session) => {
        const current = this.stored();
        if (current) {
          this.persist({ ...current, session });
        }
      },
      error: () => undefined,
    });
  }

  logout(returnUrl?: string, reason?: 'expired'): void {
    this.persist(null);
    void this.router.navigate(['/login'], {
      queryParams: { returnUrl: returnUrl || undefined, reason },
    });
  }

  /** Called by the HTTP interceptor when the server rejects the token. */
  sessionExpired(): void {
    if (this.stored()) {
      this.logout(this.router.url, 'expired');
    }
  }

  /** Called by the HTTP interceptor when the server demands a password change. */
  requirePasswordChange(): void {
    const current = this.stored();
    if (current && !current.session.user.mustChangePassword) {
      this.persist({
        ...current,
        session: { ...current.session, user: { ...current.session.user, mustChangePassword: true } },
      });
      void this.router.navigate(['/change-password']);
    }
  }

  private store(response: AuthResponse): void {
    this.persist({
      accessToken: response.accessToken,
      expiresAt: response.expiresAt,
      session: response.session,
    });
  }

  private persist(value: StoredAuth | null): void {
    this.stored.set(value);
    const storage = this.storage();
    if (!storage) {
      return;
    }
    if (value) {
      storage.setItem(STORAGE_KEY, JSON.stringify(value));
    } else {
      storage.removeItem(STORAGE_KEY);
    }
  }

  private read(): StoredAuth | null {
    try {
      const raw = this.storage()?.getItem(STORAGE_KEY);
      return raw ? (JSON.parse(raw) as StoredAuth) : null;
    } catch {
      return null;
    }
  }

  private storage(): Storage | null {
    return typeof localStorage !== 'undefined' && typeof localStorage.getItem === 'function'
      ? localStorage
      : null;
  }
}
