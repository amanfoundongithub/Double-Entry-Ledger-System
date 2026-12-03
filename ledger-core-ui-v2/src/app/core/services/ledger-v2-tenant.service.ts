import { Injectable, signal } from '@angular/core';

const TENANT_STORAGE_KEY = 'ledger-core-ui-v2.tenant-id';
const DEFAULT_TENANT_ID = 'demo';

@Injectable({ providedIn: 'root' })
export class LedgerV2TenantService {
  private readonly tenantIdSignal = signal(this.readTenantId());
  readonly tenantId = this.tenantIdSignal.asReadonly();

  setTenantId(tenantId: string): void {
    const normalized = tenantId.trim();
    if (!normalized) {
      return;
    }

    this.tenantIdSignal.set(normalized);
    if (typeof localStorage !== 'undefined' && typeof localStorage.setItem === 'function') {
      localStorage.setItem(TENANT_STORAGE_KEY, normalized);
    }
  }

  private readTenantId(): string {
    if (typeof localStorage === 'undefined' || typeof localStorage.getItem !== 'function') {
      return DEFAULT_TENANT_ID;
    }
    return localStorage.getItem(TENANT_STORAGE_KEY)?.trim() || DEFAULT_TENANT_ID;
  }
}
