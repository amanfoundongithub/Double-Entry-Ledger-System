import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { ProblemDetail } from '../models/ledger.models';
import { AuthService } from '../services/auth.service';

const LOGIN_PATH = '/api/v2/auth/login';

/**
 * Adds the bearer token and a correlation ID to v2 calls and reacts to the two
 * authentication failures the UI can recover from: an expired session and a
 * pending temporary-password change.
 */
export const apiInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.startsWith('/api/v2/')) {
    return next(req);
  }

  const auth = inject(AuthService);
  const headers: Record<string, string> = {};

  if (!req.headers.has('X-Correlation-Id')) {
    headers['X-Correlation-Id'] = crypto.randomUUID();
  }
  const token = auth.token();
  if (token && !req.url.startsWith(LOGIN_PATH)) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  return next(req.clone({ setHeaders: headers })).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && !req.url.startsWith(LOGIN_PATH)) {
        const problem = error.error as ProblemDetail | null;
        if (error.status === 401) {
          auth.sessionExpired();
        } else if (error.status === 403 && problem?.code === 'PASSWORD_CHANGE_REQUIRED') {
          auth.requirePasswordChange();
        }
      }
      return throwError(() => error);
    })
  );
};
