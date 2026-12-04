import { Page } from './ledger.models';

export type Permission =
  | 'ACCOUNT_READ'
  | 'ACCOUNT_WRITE'
  | 'JOURNAL_READ'
  | 'JOURNAL_POST'
  | 'JOURNAL_REVERSE'
  | 'PERIOD_READ'
  | 'PERIOD_MANAGE'
  | 'PERIOD_REOPEN'
  | 'TEMPLATE_READ'
  | 'TEMPLATE_WRITE'
  | 'TEMPLATE_POST'
  | 'REPORT_READ'
  | 'USER_READ'
  | 'USER_MANAGE'
  | 'AUDIT_READ'
  | 'TENANT_UPDATE'
  | 'TENANT_MANAGE';

export type RoleName =
  | 'PLATFORM_ADMIN'
  | 'TENANT_ADMIN'
  | 'CONTROLLER'
  | 'ACCOUNTANT'
  | 'AUDITOR'
  | 'VIEWER';

export type TenantStatus = 'ACTIVE' | 'SUSPENDED';
export type UserStatus = 'ACTIVE' | 'DISABLED';

export interface Tenant {
  id: string;
  name: string;
  legalName?: string | null;
  contactEmail?: string | null;
  status: TenantStatus;
  statusReason?: string | null;
  system: boolean;
  createdAt: string;
  createdBy: string;
  updatedAt: string;
}

export interface User {
  id: string;
  tenantId: string;
  email: string;
  displayName: string;
  roles: RoleName[];
  status: UserStatus;
  mustChangePassword: boolean;
  locked: boolean;
  lockedUntil?: string | null;
  lastLoginAt?: string | null;
  createdAt: string;
  createdBy: string;
  updatedAt: string;
}

export interface RoleInfo {
  name: RoleName;
  label: string;
  description: string;
  platformRole: boolean;
  permissions: Permission[];
  assignable: boolean;
}

export interface Session {
  user: User;
  tenant: Tenant;
  roles: RoleName[];
  permissions: Permission[];
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresAt: string;
  session: Session;
}

export interface UserCredential {
  user: User;
  temporaryPassword?: string | null;
}

export interface TenantCreated {
  tenant: Tenant;
  admin: User;
  temporaryPassword?: string | null;
}

export interface CreateTenantRequest {
  id: string;
  name: string;
  legalName?: string;
  contactEmail?: string;
  admin: { email: string; displayName: string; password?: string };
}

export interface CreateUserRequest {
  email: string;
  displayName: string;
  roles: RoleName[];
  password?: string;
}

export type AuditAction =
  | 'LOGIN_SUCCEEDED'
  | 'LOGIN_FAILED'
  | 'ACCOUNT_LOCKED'
  | 'PASSWORD_CHANGED'
  | 'PASSWORD_RESET'
  | 'TENANT_CREATED'
  | 'TENANT_UPDATED'
  | 'TENANT_SUSPENDED'
  | 'TENANT_ACTIVATED'
  | 'USER_CREATED'
  | 'USER_UPDATED'
  | 'USER_ROLES_CHANGED'
  | 'USER_DISABLED'
  | 'USER_ENABLED'
  | 'USER_UNLOCKED'
  | 'ACCESS_DENIED';

export interface AuditEvent {
  id: string;
  tenantId: string;
  action: AuditAction;
  actor: string;
  targetType?: string | null;
  targetId?: string | null;
  detail?: string | null;
  correlationId?: string | null;
  timestamp: string;
}

export type { Page };
