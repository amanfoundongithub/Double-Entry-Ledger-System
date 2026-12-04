import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Page } from '../models/ledger.models';
import {
  AuditAction,
  AuditEvent,
  CreateTenantRequest,
  CreateUserRequest,
  RoleInfo,
  RoleName,
  Tenant,
  TenantCreated,
  TenantStatus,
  User,
  UserCredential,
  UserStatus,
} from '../models/identity.models';

export interface UserQuery {
  q?: string;
  status?: UserStatus | '';
  role?: RoleName | '';
  page?: number;
  size?: number;
}

@Injectable({ providedIn: 'root' })
export class IdentityApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v2';

  // Organizations -----------------------------------------------------------

  listTenants(query: { q?: string; status?: TenantStatus | ''; page?: number; size?: number } = {}): Observable<Page<Tenant>> {
    let params = new HttpParams().set('page', query.page ?? 0).set('size', query.size ?? 50);
    if (query.q?.trim()) {
      params = params.set('q', query.q.trim());
    }
    if (query.status) {
      params = params.set('status', query.status);
    }
    return this.http.get<Page<Tenant>>(`${this.baseUrl}/tenants`, { params });
  }

  createTenant(request: CreateTenantRequest): Observable<TenantCreated> {
    return this.http.post<TenantCreated>(`${this.baseUrl}/tenants`, request);
  }

  suspendTenant(id: string, reason: string): Observable<Tenant> {
    return this.http.patch<Tenant>(`${this.baseUrl}/tenants/${encodeURIComponent(id)}/suspend`, { reason });
  }

  activateTenant(id: string): Observable<Tenant> {
    return this.http.patch<Tenant>(`${this.baseUrl}/tenants/${encodeURIComponent(id)}/activate`, null);
  }

  getCurrentTenant(): Observable<Tenant> {
    return this.http.get<Tenant>(`${this.baseUrl}/tenants/current`);
  }

  updateCurrentTenant(request: { name: string; legalName?: string; contactEmail?: string }): Observable<Tenant> {
    return this.http.put<Tenant>(`${this.baseUrl}/tenants/current`, request);
  }

  // Users and roles ---------------------------------------------------------
  // A platform operator manages another organization by passing its tenant ID.

  listRoles(tenantId?: string): Observable<RoleInfo[]> {
    return this.http.get<RoleInfo[]>(`${this.baseUrl}/roles`, { headers: this.tenantHeader(tenantId) });
  }

  listUsers(query: UserQuery = {}, tenantId?: string): Observable<Page<User>> {
    let params = new HttpParams().set('page', query.page ?? 0).set('size', query.size ?? 50);
    if (query.q?.trim()) {
      params = params.set('q', query.q.trim());
    }
    if (query.status) {
      params = params.set('status', query.status);
    }
    if (query.role) {
      params = params.set('role', query.role);
    }
    return this.http.get<Page<User>>(`${this.baseUrl}/users`, { params, headers: this.tenantHeader(tenantId) });
  }

  createUser(request: CreateUserRequest, tenantId?: string): Observable<UserCredential> {
    return this.http.post<UserCredential>(`${this.baseUrl}/users`, request, { headers: this.tenantHeader(tenantId) });
  }

  updateUser(id: string, displayName: string, tenantId?: string): Observable<User> {
    return this.http.put<User>(`${this.baseUrl}/users/${encodeURIComponent(id)}`, { displayName }, { headers: this.tenantHeader(tenantId) });
  }

  updateRoles(id: string, roles: RoleName[], tenantId?: string): Observable<User> {
    return this.http.put<User>(`${this.baseUrl}/users/${encodeURIComponent(id)}/roles`, { roles }, { headers: this.tenantHeader(tenantId) });
  }

  disableUser(id: string, tenantId?: string): Observable<User> {
    return this.userAction(id, 'disable', tenantId);
  }

  enableUser(id: string, tenantId?: string): Observable<User> {
    return this.userAction(id, 'enable', tenantId);
  }

  unlockUser(id: string, tenantId?: string): Observable<User> {
    return this.userAction(id, 'unlock', tenantId);
  }

  resetPassword(id: string, tenantId?: string): Observable<UserCredential> {
    return this.http.post<UserCredential>(`${this.baseUrl}/users/${encodeURIComponent(id)}/reset-password`, null, {
      headers: this.tenantHeader(tenantId),
    });
  }

  // Audit -------------------------------------------------------------------

  listAuditEvents(action: AuditAction | '' = '', page = 0, tenantId?: string): Observable<Page<AuditEvent>> {
    let params = new HttpParams().set('page', page).set('size', 25);
    if (action) {
      params = params.set('action', action);
    }
    return this.http.get<Page<AuditEvent>>(`${this.baseUrl}/audit-logs`, { params, headers: this.tenantHeader(tenantId) });
  }

  private userAction(id: string, action: 'disable' | 'enable' | 'unlock', tenantId?: string): Observable<User> {
    return this.http.patch<User>(`${this.baseUrl}/users/${encodeURIComponent(id)}/${action}`, null, {
      headers: this.tenantHeader(tenantId),
    });
  }

  private tenantHeader(tenantId?: string): HttpHeaders {
    return tenantId ? new HttpHeaders({ 'X-Tenant-ID': tenantId }) : new HttpHeaders();
  }
}
