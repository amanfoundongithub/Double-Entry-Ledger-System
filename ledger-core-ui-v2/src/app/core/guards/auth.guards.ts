import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Permission } from '../models/identity.models';
import { AuthService } from '../services/auth.service';
import { NotificationService } from '../services/notification.service';

/** Requires a valid session; sends users with a temporary password to the change-password page. */
export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  if (!auth.isAuthenticated()) {
    return router.createUrlTree(['/login'], {
      queryParams: { returnUrl: state.url === '/' ? undefined : state.url },
    });
  }
  if (auth.mustChangePassword() && !state.url.startsWith('/change-password')) {
    return router.createUrlTree(['/change-password']);
  }
  return true;
};

/** Keeps signed-in users away from the login page. */
export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.isAuthenticated() ? inject(Router).createUrlTree(['/dashboard']) : true;
};

/** Requires every listed permission; others are sent to the dashboard. */
export const permissionGuard =
  (...required: Permission[]): CanActivateFn =>
  () => {
    const auth = inject(AuthService);
    if (auth.can(...required)) {
      return true;
    }
    inject(NotificationService).error('Your role does not include access to that area.', 'Access Denied');
    return inject(Router).createUrlTree(['/dashboard']);
  };
