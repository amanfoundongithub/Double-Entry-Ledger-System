import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router, UrlTree } from '@angular/router';
import { authGuard, guestGuard, permissionGuard } from './auth.guards';
import { AuthResponse, Permission } from '../models/identity.models';
import { stubLocalStorage } from '../testing/local-storage.stub';
import { AuthService } from '../services/auth.service';
import { NotificationService } from '../services/notification.service';

function response(permissions: Permission[], mustChangePassword = false): AuthResponse {
  return {
    accessToken: 't',
    tokenType: 'Bearer',
    expiresAt: new Date(Date.now() + 3_600_000).toISOString(),
    session: {
      user: {
        id: 'u1', tenantId: 'a', email: 'a@a.test', displayName: 'A', roles: ['VIEWER'], status: 'ACTIVE',
        mustChangePassword, locked: false, createdAt: '', createdBy: '', updatedAt: '',
      },
      tenant: { id: 'a', name: 'A', status: 'ACTIVE', system: false, createdAt: '', createdBy: '', updatedAt: '' },
      roles: ['VIEWER'],
      permissions,
    },
  };
}

describe('auth guards', () => {
  let auth: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    stubLocalStorage();
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => vi.unstubAllGlobals());

  function signIn(permissions: Permission[], mustChangePassword = false): void {
    auth.login('a', 'a@a.test', 'pw').subscribe();
    http.expectOne('/api/v2/auth/login').flush(response(permissions, mustChangePassword));
  }

  const run = (guard: ReturnType<typeof permissionGuard>, url = '/x') =>
    TestBed.runInInjectionContext(() => guard({} as never, { url } as never));

  it('sends anonymous visitors to the login page and remembers where they were going', () => {
    const result = TestBed.runInInjectionContext(() => authGuard({} as never, { url: '/journal' } as never)) as UrlTree;
    expect(TestBed.inject(Router).serializeUrl(result)).toBe('/login?returnUrl=%2Fjournal');
  });

  it('lets signed-in users through', () => {
    signIn(['ACCOUNT_READ']);
    expect(TestBed.runInInjectionContext(() => authGuard({} as never, { url: '/accounts' } as never))).toBe(true);
  });

  it('forces a temporary password to be changed before anything else', () => {
    signIn(['ACCOUNT_READ'], true);
    const result = TestBed.runInInjectionContext(() => authGuard({} as never, { url: '/accounts' } as never)) as UrlTree;
    expect(TestBed.inject(Router).serializeUrl(result)).toBe('/change-password');
    expect(TestBed.runInInjectionContext(() => authGuard({} as never, { url: '/change-password' } as never))).toBe(true);
  });

  it('keeps signed-in users off the login page', () => {
    signIn([]);
    const result = TestBed.runInInjectionContext(() => guestGuard({} as never, {} as never)) as UrlTree;
    expect(TestBed.inject(Router).serializeUrl(result)).toBe('/dashboard');
  });

  it('grants access only when every permission is held', () => {
    signIn(['JOURNAL_READ']);
    expect(run(permissionGuard('JOURNAL_READ'))).toBe(true);

    const denied = run(permissionGuard('JOURNAL_READ', 'JOURNAL_POST')) as UrlTree;
    expect(TestBed.inject(Router).serializeUrl(denied)).toBe('/dashboard');
    expect(TestBed.inject(NotificationService).messages()[0].title).toBe('Access Denied');
  });
});
