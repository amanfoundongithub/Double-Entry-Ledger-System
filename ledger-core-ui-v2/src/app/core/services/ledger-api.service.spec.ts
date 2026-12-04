import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { apiInterceptor } from '../interceptors/api.interceptor';
import { AuthResponse } from '../models/identity.models';
import { stubLocalStorage } from '../testing/local-storage.stub';
import { AuthService } from './auth.service';
import { LedgerApiService } from './ledger-api.service';

function authResponse(overrides: Partial<AuthResponse> = {}): AuthResponse {
  return {
    accessToken: 'token-123',
    tokenType: 'Bearer',
    expiresAt: new Date(Date.now() + 3_600_000).toISOString(),
    session: {
      user: {
        id: 'u1', tenantId: 'tenant-a', email: 'ann@a.test', displayName: 'Ann', roles: ['ACCOUNTANT'],
        status: 'ACTIVE', mustChangePassword: false, locked: false, createdAt: '', createdBy: '', updatedAt: '',
      },
      tenant: { id: 'tenant-a', name: 'Tenant A', status: 'ACTIVE', system: false, createdAt: '', createdBy: '', updatedAt: '' },
      roles: ['ACCOUNTANT'],
      permissions: ['ACCOUNT_READ', 'JOURNAL_POST'],
    },
    ...overrides,
  };
}

describe('LedgerApiService', () => {
  let service: LedgerApiService;
  let http: HttpTestingController;
  let auth: AuthService;

  beforeEach(() => {
    stubLocalStorage();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([
          { path: 'login', children: [] },
          { path: 'change-password', children: [] },
        ]),
        provideHttpClient(withInterceptors([apiInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    service = TestBed.inject(LedgerApiService);
    http = TestBed.inject(HttpTestingController);
    auth = TestBed.inject(AuthService);
  });

  afterEach(() => {
    http.verify();
    vi.unstubAllGlobals();
  });

  function signIn(): void {
    auth.login('Tenant-A', 'ann@a.test', 'pw').subscribe();
    http.expectOne('/api/v2/auth/login').flush(authResponse());
  }

  it('sends the bearer token and a correlation ID, and never a tenant or user header', () => {
    signIn();
    service.listAccounts().subscribe();

    const request = http.expectOne((req) => req.url === '/api/v2/accounts' && req.params.get('size') === '100');
    expect(request.request.method).toBe('GET');
    expect(request.request.headers.get('Authorization')).toBe('Bearer token-123');
    expect(request.request.headers.get('X-Correlation-Id')).toBeTruthy();
    expect(request.request.headers.has('X-Tenant-ID')).toBe(false);
    expect(request.request.headers.has('X-User-ID')).toBe(false);
    request.flush({ content: [], totalElements: 0, totalPages: 0, number: 0, size: 100 });
  });

  it('does not attach a token to the login call', () => {
    signIn();
    auth.login('tenant-a', 'ann@a.test', 'pw').subscribe();

    const request = http.expectOne('/api/v2/auth/login');
    expect(request.request.headers.has('Authorization')).toBe(false);
    request.flush(authResponse());
  });

  it('adds an idempotency key when posting journal entries', () => {
    signIn();
    service.postJournalEntry({ description: 'Opening entry', currency: 'INR', lines: [] }).subscribe();

    const request = http.expectOne('/api/v2/journal-entries');
    expect(request.request.method).toBe('POST');
    expect(request.request.headers.get('Idempotency-Key')).toBeTruthy();
    request.flush({});
  });

  it('sends period lifecycle reasons in the request body', () => {
    signIn();
    service.closePeriod('2026-12', 'Month-end close').subscribe();

    const request = http.expectOne('/api/v2/periods/2026-12/close');
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toEqual({ reason: 'Month-end close' });
    request.flush({});
  });

  it('uses the template instantiate route and idempotency key', () => {
    signIn();
    service.instantiateTemplate('MONTH-END', { baseAmount: 125 }).subscribe();

    const request = http.expectOne('/api/v2/templates/MONTH-END/instantiate');
    expect(request.request.body).toEqual({ baseAmount: 125 });
    expect(request.request.headers.get('Idempotency-Key')).toBeTruthy();
    request.flush({});
  });

  it('clears the session when the API answers 401', () => {
    signIn();
    expect(auth.isAuthenticated()).toBe(true);

    service.listAccounts().subscribe({ error: () => undefined });
    http
      .expectOne((req) => req.url === '/api/v2/accounts')
      .flush({ code: 'UNAUTHENTICATED' }, { status: 401, statusText: 'Unauthorized' });

    expect(auth.isAuthenticated()).toBe(false);
  });

  it('flags a pending password change when the API demands one', () => {
    signIn();
    service.listAccounts().subscribe({ error: () => undefined });
    http
      .expectOne((req) => req.url === '/api/v2/accounts')
      .flush({ code: 'PASSWORD_CHANGE_REQUIRED' }, { status: 403, statusText: 'Forbidden' });

    expect(auth.mustChangePassword()).toBe(true);
  });
});
