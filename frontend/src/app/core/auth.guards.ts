import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { map } from 'rxjs';
import { AuthService } from './auth.service';

export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);

  return auth.bootstrapSession().pipe(
    map(() => {
      if (auth.isAuthenticated()) return true;
      return router.createUrlTree(['/login']);
    })
  );
};

export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);

  return auth.bootstrapSession().pipe(
    map(() => {
      if (!auth.isAuthenticated()) return true;
      return router.createUrlTree([auth.defaultDashboardRoute()]);
    })
  );
};

export function roleGuard(...allowedRoles: string[]): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.isAuthenticated()) return router.createUrlTree(['/login']);
    const allowed = allowedRoles.some((r) => auth.hasRole(r));
    return allowed ? true : router.createUrlTree([auth.defaultDashboardRoute()]);
  };
}
