import { provideHttpClient, withInterceptors } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ledgerHeadersInterceptor } from '../interceptors/ledger-http.interceptor';
import { LedgerV2TenantService } from './ledger-v2-tenant.service';
import { LedgerV2ApiService } from './ledger-v2-api.service';

describe('LedgerV2ApiService', () => {
  let service: LedgerV2ApiService;
  let http: HttpTestingController;
  let tenantService: LedgerV2TenantService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([ledgerHeadersInterceptor])),
        provideHttpClientTesting(),
        LedgerV2ApiService,
        LedgerV2TenantService,
      ],
    });
    service = TestBed.inject(LedgerV2ApiService);
    http = TestBed.inject(HttpTestingController);
    tenantService = TestBed.inject(LedgerV2TenantService);
    tenantService.setTenantId('tenant-a');
  });

  afterEach(() => http.verify());

  it('loads accounts from v2 with the selected tenant header', () => {
    service.listAccounts().subscribe();

    const request = http.expectOne(
      (req) => req.url === '/api/v2/accounts' && req.params.get('size') === '100'
    );
    expect(request.request.method).toBe('GET');
    expect(request.request.headers.get('X-Tenant-ID')).toBe('tenant-a');
    expect(request.request.headers.get('X-Correlation-Id')).toBeTruthy();
    request.flush({ content: [], totalElements: 0, totalPages: 0, number: 0, size: 100 });
  });

  it('posts journal entries with actor, tenant, and idempotency headers', () => {
    service.postJournalEntry({
      description: 'Opening entry',
      currency: 'INR',
      lines: [],
    }).subscribe();

    const request = http.expectOne('/api/v2/journal-entries');
    expect(request.request.method).toBe('POST');
    expect(request.request.headers.get('X-Tenant-ID')).toBe('tenant-a');
    expect(request.request.headers.get('X-User-ID')).toBe('ledger-core-ui');
    expect(request.request.headers.get('Idempotency-Key')).toBeTruthy();
    request.flush({});
  });

  it('sends period lifecycle reasons in the v2 request body', () => {
    service.closePeriod('2026-12', 'Month-end close').subscribe();

    const request = http.expectOne('/api/v2/periods/2026-12/close');
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toEqual({ reason: 'Month-end close' });
    expect(request.request.headers.get('X-Tenant-ID')).toBe('tenant-a');
    request.flush({});
  });

  it('uses the v2 template instantiate route and idempotency key', () => {
    service.instantiateTemplate('MONTH-END', { baseAmount: 125 }).subscribe();

    const request = http.expectOne('/api/v2/templates/MONTH-END/instantiate');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ baseAmount: 125 });
    expect(request.request.headers.get('Idempotency-Key')).toBeTruthy();
    expect(request.request.headers.get('X-Tenant-ID')).toBe('tenant-a');
    request.flush({});
  });
});
