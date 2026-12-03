import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { LedgerV2TenantService } from '../services/ledger-v2-tenant.service';

const MUTATING_METHODS = new Set(['POST', 'PUT', 'PATCH', 'DELETE']);

export const ledgerHeadersInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.includes('/api/v2/')) {
    return next(req);
  }

  const tenantService = inject(LedgerV2TenantService);
  const headersToSet: Record<string, string> = {};

  if (!req.headers.has('X-Correlation-Id')) {
    headersToSet['X-Correlation-Id'] = crypto.randomUUID();
  }

  if (!req.headers.has('X-Tenant-ID')) {
    headersToSet['X-Tenant-ID'] = tenantService.tenantId();
  }

  if (MUTATING_METHODS.has(req.method.toUpperCase()) && !req.headers.has('X-User-ID')) {
    headersToSet['X-User-ID'] = 'ledger-core-ui';
  }

  return next(req.clone({ setHeaders: headersToSet }));
};
